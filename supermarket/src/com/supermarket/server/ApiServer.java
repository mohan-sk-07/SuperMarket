package com.supermarket.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.supermarket.exception.InsufficientStockException;
import com.supermarket.service.*;
import com.supermarket.util.Json;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Executors;

/** Entry point: serves the REST API under /api and the web UI from the web/ folder. */
public class ApiServer {
    private static final InventoryService inventory = new InventoryService();
    private static final BillingService billing = new BillingService();
    private static final ReportService reports = new ReportService();
    private static final Path WEB = Paths.get(System.getenv().getOrDefault("WEB_DIR", "web")).toAbsolutePath().normalize();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", ApiServer::handleApi);
        server.createContext("/", ApiServer::handleStatic);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Supermarket system running at http://localhost:" + port);
    }

    // ------------------------------------------------------------------ API
    private static void handleApi(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            String[] p = path.length() > 5 ? path.substring(5).split("/") : new String[] {""};
            String m = ex.getRequestMethod();
            Map<String, Object> body = new LinkedHashMap<>();
            if (m.equals("POST") || m.equals("PUT")) {
                String raw = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                if (!raw.trim().isEmpty()) {
                    @SuppressWarnings("unchecked") Map<String, Object> parsed = (Map<String, Object>) Json.parse(raw);
                    body = parsed;
                }
            }
            send(ex, 200, Json.stringify(route(m, p, body)));
        } catch (InsufficientStockException e) {
            send(ex, 409, error(e.getMessage()));
        } catch (NoSuchElementException e) {
            send(ex, 404, error(e.getMessage()));
        } catch (IllegalArgumentException | ClassCastException | StringIndexOutOfBoundsException
                 | java.time.format.DateTimeParseException e) {
            send(ex, 400, error(e instanceof IllegalArgumentException ? e.getMessage() : "Invalid request data"));
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, error("Something went wrong on the server"));
        }
    }

    private static Object route(String m, String[] p, Map<String, Object> b) throws InsufficientStockException {
        boolean get = m.equals("GET"), post = m.equals("POST");
        switch (p[0]) {
            case "products":
                if (p.length == 1 && get) return inventory.list();
                if (p.length == 1 && post) return inventory.add(b);
                if (p.length == 2 && m.equals("PUT")) return inventory.update(p[1], b);
                if (p.length == 2 && m.equals("DELETE")) { inventory.delete(p[1]); return Collections.singletonMap("deleted", true); }
                if (p.length == 3 && p[2].equals("stock") && post) return inventory.addStock(p[1], Json.integer(b, "quantity", 0));
                break;
            case "categories":
                if (get) return inventory.categories();
                if (post) return inventory.addCategory(b);
                break;
            case "counters":
                if (get) return billing.counters();
                if (post) return billing.addCounter(b);
                break;
            case "bills":
                if (p.length == 1 && get) return billing.bills();
                if (p.length == 1 && post) return billing.checkout(b);
                if (p.length == 2 && get) return billing.bill(p[1]);
                break;
            case "reports":
                if (get) return reports.summary();
                break;
            default:
        }
        throw new NoSuchElementException("Unknown request: " + m + " /api/" + String.join("/", p));
    }

    private static String error(String msg) { return Json.stringify(Collections.singletonMap("error", msg)); }

    private static void send(HttpExchange ex, int code, String json) throws IOException {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, data.length);
        ex.getResponseBody().write(data);
        ex.close();
    }

    // --------------------------------------------------------------- static
    private static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = WEB.resolve(path.substring(1)).normalize();
        if (!file.startsWith(WEB) || !Files.isRegularFile(file)) {
            byte[] nf = "Not found".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, nf.length);
            ex.getResponseBody().write(nf);
            ex.close();
            return;
        }
        String name = file.getFileName().toString();
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                    : name.endsWith(".css") ? "text/css; charset=utf-8"
                    : name.endsWith(".js") ? "application/javascript; charset=utf-8"
                    : name.endsWith(".svg") ? "image/svg+xml" : "application/octet-stream";
        byte[] data = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(200, data.length);
        ex.getResponseBody().write(data);
        ex.close();
    }
}
