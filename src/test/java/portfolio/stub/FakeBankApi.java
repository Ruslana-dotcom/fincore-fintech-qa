package portfolio.stub;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A tiny stand-in for the banking API so the tests can run on any machine.
 * Keeps everything in memory and uses only the JDK.
 */
public class FakeBankApi {

    private final Map<String, BigDecimal> balances = new HashMap<>(Map.of(
            "acc-1001", new BigDecimal("1000.00"),
            "acc-1003", new BigDecimal("500.00"),
            "acc-2002", new BigDecimal("0.00"),
            "acc-low-balance", new BigDecimal("10.00")));
    private final Map<String, String> processed = new HashMap<>();

    public static HttpServer start(int port) throws IOException {
        FakeBankApi api = new FakeBankApi();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", api::handle);
        server.start();
        return server;
    }

    public static void main(String[] args) throws IOException {
        start(8089);
        System.out.println("Fake API is running on http://localhost:8089 (Ctrl+C to stop)");
    }

    private void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if (method.equals("POST") && path.equals("/api/transfers")) {
            transfer(exchange);
        } else if (method.equals("GET") && path.matches("/api/accounts/[^/]+/balance")) {
            String id = path.split("/")[3];
            if (!balances.containsKey(id)) {
                error(exchange, 404, "ACCOUNT_NOT_FOUND", "Unknown account");
                return;
            }
            send(exchange, 200, "{\"currency\":\"EUR\",\"available\":" + balances.get(id) + "}");
        } else if (method.equals("GET") && path.equals("/login")) {
            respond(exchange, 200, "text/html; charset=utf-8", LOGIN_PAGE);
        } else {
            error(exchange, 404, "NOT_FOUND", "No such endpoint");
        }
    }

    private void transfer(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String key = field(body, "idempotencyKey");

        // A retry with the same key gets the original answer and moves no money.
        if (processed.containsKey(key)) {
            send(exchange, 200, processed.get(key));
            return;
        }

        String from = field(body, "fromAccount");
        String to = field(body, "toAccount");
        BigDecimal amount = number(body, "amount");

        if (key.isEmpty() || amount.signum() <= 0) {
            error(exchange, 400, "INVALID_REQUEST", "Key and a positive amount are required");
        } else if (!balances.containsKey(from) || !balances.containsKey(to)) {
            error(exchange, 404, "ACCOUNT_NOT_FOUND", "Unknown account");
        } else if (balances.get(from).compareTo(amount) < 0) {
            error(exchange, 409, "INSUFFICIENT_FUNDS", "Not enough money on the account");
        } else {
            balances.merge(from, amount.negate(), BigDecimal::add);
            balances.merge(to, amount, BigDecimal::add);
            String result = "{\"transferId\":\"" + UUID.randomUUID() + "\",\"status\":\"COMPLETED\","
                    + "\"currency\":\"EUR\",\"amount\":" + amount.setScale(2) + "}";
            processed.put(key, result);
            send(exchange, 201, result);
        }
    }

    private static final String LOGIN_PAGE = """
            <!doctype html>
            <title>FinCore demo</title>
            <h1 data-testid="page-heading">Sign in</h1>
            <form onsubmit="document.querySelector('h1').textContent = 'Accounts'; this.hidden = true; return false">
              <input data-testid="username" required>
              <input data-testid="password" type="password" required>
              <button data-testid="sign-in">Sign in</button>
            </form>
            """;

    private static String field(String body, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*(?:\"([^\"]*)\"|(-?[0-9.]+))").matcher(body);
        if (!m.find()) {
            return "";
        }
        return m.group(1) != null ? m.group(1) : m.group(2);
    }

    private static BigDecimal number(String body, String name) {
        String value = field(body, name);
        return value.isEmpty() ? BigDecimal.ZERO : new BigDecimal(value);
    }

    private static void error(HttpExchange exchange, int status, String code, String message) throws IOException {
        send(exchange, status, "{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        respond(exchange, status, "application/json", json);
    }

    private static void respond(HttpExchange exchange, int status, String type, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
