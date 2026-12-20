// Keep the browser preview separate from Causeway on port 8080.
if (config.devServer) {
    config.devServer.host = "127.0.0.1";
    config.devServer.port = 8123;
    config.devServer.open = false;
}
