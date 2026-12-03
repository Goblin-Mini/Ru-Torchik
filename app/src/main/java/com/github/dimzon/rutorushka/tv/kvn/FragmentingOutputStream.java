package com.github.dimzon.rutorushka.tv.kvn;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.util.List;

/**
 * Output stream that rewrites the very first TLS record.
 *
 * The record is split around SNI (see TlsFragmenter) and sent in two halves
 * with an urgent (OOB) byte in between. On this provider the pure split is not
 * enough, but the OOB variant works -- verified against rutor.is without any
 * tunnel and without TTL manipulation.
 */
class FragmentingOutputStream extends OutputStream {

    private static final int MAX_TLS_RECORD = 16 * 1024 + 5;
    private static final int OOB_DELAY_MS = 5;

    private final OutputStream out;
    private final Socket socket;
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final boolean enabled;
    private boolean done;

    FragmentingOutputStream(OutputStream out, Socket socket, boolean enabled) {
        this.out = out;
        this.socket = socket;
        this.enabled = enabled;
        if (enabled) {
            try {
                socket.setTcpNoDelay(true);
            } catch (IOException ignored) {
                // Best effort: disable Nagle before sending the urgent byte.
            }
        }
    }

    @Override
    public void write(int b) throws IOException {
        write(new byte[] { (byte) b }, 0, 1);
    }

    @Override
    public void write(byte[] bytes) throws IOException {
        write(bytes, 0, bytes.length);
    }

    @Override
    public void write(byte[] bytes, int off, int len) throws IOException {
        if (done || !enabled) {
            out.write(bytes, off, len);
            return;
        }
        buffer.write(bytes, off, len);
        drainCompleteRecord();
    }

    /** Waits until a full first TLS record is buffered, then fragments it. */
    private void drainCompleteRecord() throws IOException {
        byte[] data = buffer.toByteArray();
        if (data.length < 5) {
            return;
        }

        boolean looksLikeTls = (data[0] & 0xFF) == 0x16 && (data[1] & 0xFF) == 0x03;
        if (!looksLikeTls || data.length > MAX_TLS_RECORD) {
            flushPlain();
            return;
        }

        int recordLen = ((data[3] & 0xFF) << 8) | (data[4] & 0xFF);
        if (data.length < 5 + recordLen) {
            return;
        }

        byte[] head = new byte[5];
        System.arraycopy(data, 0, head, 0, 5);
        byte[] body = new byte[recordLen];
        System.arraycopy(data, 5, body, 0, recordLen);

        List<byte[]> parts = TlsFragmenter.fragment(head, body);
        buffer.reset();
        done = true;

        if (parts.size() > 1) {
            int mid = parts.size() / 2;
            for (int i = 0; i < mid; i++) {
                out.write(parts.get(i));
            }
            out.flush();

            try {
                socket.sendUrgentData(0);
                try {
                    Thread.sleep(OOB_DELAY_MS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            } catch (IOException ignored) {
                // Some platforms do not allow OOB; the split records are still sent.
            }

            for (int i = mid; i < parts.size(); i++) {
                out.write(parts.get(i));
            }
        } else {
            for (int i = 0; i < parts.size(); i++) {
                out.write(parts.get(i));
            }
        }
        out.flush();

        int extra = data.length - (5 + recordLen);
        if (extra > 0) {
            out.write(data, 5 + recordLen, extra);
        }
    }

    private void flushPlain() throws IOException {
        byte[] data = buffer.toByteArray();
        buffer.reset();
        done = true;
        out.write(data);
    }

    @Override
    public void flush() throws IOException {
        // Do not emit an incomplete TLS record. The TLS layer writes the
        // complete record before asking for a flush anyway.
        out.flush();
    }

    @Override
    public void close() throws IOException {
        if (!done && buffer.size() > 0) {
            flushPlain();
        }
        out.close();
    }
}
