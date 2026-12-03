package com.github.dimzon.rutorushka.tv.kvn;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import javax.net.SocketFactory;

/** SocketFactory to be installed on OkHttpClient.Builder.socketFactory(). */
public class FragmentingSocketFactory extends SocketFactory {

    private final SocketFactory delegate;
    private final FragmentPolicy policy;

    public FragmentingSocketFactory() {
        this(null, null);
    }

    public FragmentingSocketFactory(FragmentPolicy policy) {
        this(null, policy);
    }

    public FragmentingSocketFactory(SocketFactory delegate, FragmentPolicy policy) {
        this.delegate = delegate == null ? SocketFactory.getDefault() : delegate;
        this.policy = policy;
    }

    private Socket wrap(Socket socket) {
        return new FragmentingSocket(socket, policy);
    }

    @Override
    public Socket createSocket() throws IOException {
        return wrap(delegate.createSocket());
    }

    @Override
    public Socket createSocket(String host, int port) throws IOException {
        return wrap(delegate.createSocket(host, port));
    }

    @Override
    public Socket createSocket(String host, int port, InetAddress localAddress, int localPort)
            throws IOException {
        return wrap(delegate.createSocket(host, port, localAddress, localPort));
    }

    @Override
    public Socket createSocket(InetAddress host, int port) throws IOException {
        return wrap(delegate.createSocket(host, port));
    }

    @Override
    public Socket createSocket(InetAddress address, int port, InetAddress localAddress,
            int localPort) throws IOException {
        return wrap(delegate.createSocket(address, port, localAddress, localPort));
    }
}
