package com.github.dimzon.rutorushka.tv.kvn;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Splits a TLS ClientHello record into several TLS records around the SNI field.
 *
 * The resulting records remain valid TLS, but an inspecting middlebox that
 * looks for the domain in a single ClientHello record can no longer see it.
 */
public final class TlsFragmenter {

    private static final int TLS_HANDSHAKE = 0x16;
    private static final byte[] FRAGMENT_PREFIX = new byte[] { 0x16, 0x03, 0x04 };
    private static final int SNI_CHUNK_SIZE = 2;

    private TlsFragmenter() {
    }

    /**
     * @param head original 5-byte TLS record header
     * @param body original TLS record body
     * @return list of TLS records; the first element is a single record when SNI was not found
     */
    public static List<byte[]> fragment(byte[] head, byte[] body) {
        List<byte[]> result = new ArrayList<byte[]>();
        int[] sni = extractSniPosition(body);
        if (sni == null) {
            result.add(concat(head, body));
            return result;
        }

        int start = sni[0];
        int end = sni[1];
        byte[] before = Arrays.copyOfRange(body, 0, start);
        byte[] name = Arrays.copyOfRange(body, start, end);
        byte[] after = Arrays.copyOfRange(body, end, body.length);

        result.add(record(before));
        for (int i = 0; i < name.length; i += SNI_CHUNK_SIZE) {
            int to = Math.min(i + SNI_CHUNK_SIZE, name.length);
            result.add(record(Arrays.copyOfRange(name, i, to)));
        }
        result.add(record(after));
        return result;
    }

    /** Locates the server_name bytes inside a ClientHello body. */
    private static int[] extractSniPosition(byte[] data) {
        for (int i = 0; i < data.length - 8; i++) {
            if (data[i] == 0 && data[i + 1] == 0 && data[i + 2] == 0
                    && data[i + 4] == 0 && data[i + 6] == 0 && data[i + 7] == 0) {
                int extLen = data[i + 3] & 0xFF;
                int listLen = data[i + 5] & 0xFF;
                int nameLen = data[i + 8] & 0xFF;
                if (extLen - listLen == 2 && listLen - nameLen == 3) {
                    int start = i + 9;
                    int end = start + nameLen;
                    if (end <= data.length) {
                        return new int[] { start, end };
                    }
                }
            }
        }
        return null;
    }

    private static byte[] record(byte[] payload) {
        byte[] out = new byte[5 + payload.length];
        out[0] = (byte) TLS_HANDSHAKE;
        out[1] = 0x03;
        out[2] = 0x04;
        out[3] = (byte) (payload.length >> 8);
        out[4] = (byte) payload.length;
        System.arraycopy(payload, 0, out, 5, payload.length);
        return out;
    }

    private static byte[] concat(byte[] a, byte[] b) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(a.length + b.length);
        out.write(a, 0, a.length);
        out.write(b, 0, b.length);
        return out.toByteArray();
    }
}
