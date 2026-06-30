package com.electricity.database;

import com.electricity.model.Consumer;
import com.electricity.model.Bill;
import com.electricity.model.Rates;
import com.electricity.ui.AdminDashboardFrame;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class WebServer {
    private static DatabaseHelper dbHelper;

    public static void start(DatabaseHelper db, int port) throws IOException {
        dbHelper = db;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Core Static and API Routes
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/login", new LoginHandler());
        server.createContext("/api/stats", new StatsHandler());
        server.createContext("/api/consumers", new ConsumersHandler());
        server.createContext("/api/consumers/add", new AddConsumerHandler());
        server.createContext("/api/consumers/update", new UpdateConsumerHandler());
        server.createContext("/api/consumers/delete", new DeleteConsumerHandler());
        server.createContext("/api/rates", new RatesHandler());
        server.createContext("/api/rates/save", new SaveRatesHandler());
        server.createContext("/api/bills/latest", new LatestBillHandler());
        server.createContext("/api/bills/calculate", new CalculateBillHandler());
        server.createContext("/api/bills/add", new AddBillHandler());
        server.createContext("/api/bills/list", new ListBillsHandler());
        server.createContext("/api/bills/pay", new PayBillHandler());
        server.createContext("/api/bills/invoice", new InvoiceHandler());
        server.createContext("/api/bills/delete", new DeleteBillHandler());

        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        server.start();
        System.out.println("Embedded REST Web Server listening on http://localhost:" + port);
    }

    // Helper to send text/JSON responses
    private static void sendResponse(HttpExchange exchange, int statusCode, String response, String contentType) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    // Helper to parse query parameters
    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> result = new HashMap<>();
        if (query == null || query.isEmpty()) return result;
        for (String param : query.split("&")) {
            String[] entry = param.split("=");
            if (entry.length > 1) {
                try {
                    result.put(entry[0], URLDecoder.decode(entry[1], StandardCharsets.UTF_8.name()));
                } catch (UnsupportedEncodingException e) {
                    result.put(entry[0], entry[1]);
                }
            } else {
                result.put(entry[0], "");
            }
        }
        return result;
    }

    // Helper to read request body
    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            return br.lines().collect(Collectors.joining("\n"));
        }
    }

    // JSON String Escaper
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // JSON Field Extractor (simple regex wrapper)
    private static String getJsonVal(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        Pattern numPattern = Pattern.compile("\"" + key + "\"\\s*:\\s*([0-9.-]+)");
        Matcher numMatcher = numPattern.matcher(json);
        if (numMatcher.find()) {
            return numMatcher.group(1);
        }
        return "";
    }

    // ------------------------------------------------------------------
    // STATIC FILE SERVER
    // ------------------------------------------------------------------
    private static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }

            String filePath = "web" + path;
            File file = new File(filePath);

            if (!file.exists() || file.isDirectory()) {
                sendResponse(exchange, 404, "404 Not Found", "text/plain");
                return;
            }

            String contentType = "text/html";
            if (path.endsWith(".css")) {
                contentType = "text/css";
            } else if (path.endsWith(".js")) {
                contentType = "application/javascript";
            }

            byte[] fileBytes = Files.readAllBytes(Paths.get(filePath));
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, fileBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(fileBytes);
            }
        }
    }

    // ------------------------------------------------------------------
    // AUTHENTICATION
    // ------------------------------------------------------------------
    private static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String username = params.get("username");
            String password = params.get("password");

            DatabaseHelper.UserSession session = dbHelper.authenticate(username, password);
            if (session != null) {
                String response = String.format("{\"success\":true,\"role\":\"%s\",\"consumerId\":\"%s\"}",
                        session.getRole(), esc(session.getConsumerId()));
                sendResponse(exchange, 200, response, "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false}", "application/json");
            }
        }
    }

    // ------------------------------------------------------------------
    // OVERVIEW STATS
    // ------------------------------------------------------------------
    private static class StatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            List<Bill> bills = dbHelper.getAllBills();
            List<Consumer> consumers = dbHelper.getAllConsumers();

            double rev = 0;
            double pend = 0;
            double units = 0;

            for (Bill b : bills) {
                units += b.getUnitsConsumed();
                if ("Paid".equalsIgnoreCase(b.getStatus())) {
                    rev += b.getTotalAmount();
                } else {
                    pend += b.getTotalAmount();
                }
            }

            // Group consumption by month
            Map<String, Double> demand = new LinkedHashMap<>();
            String[] monthsOrder = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
            for (String m : monthsOrder) demand.put(m, 0.0);

            for (Bill b : bills) {
                String mKey = b.getMonth().substring(0, Math.min(3, b.getMonth().length()));
                if (demand.containsKey(mKey)) {
                    demand.put(mKey, demand.get(mKey) + b.getUnitsConsumed());
                }
            }

            StringBuilder demandJson = new StringBuilder("{");
            int idx = 0;
            for (Map.Entry<String, Double> entry : demand.entrySet()) {
                demandJson.append(String.format("\"%s\":%.1f", entry.getKey(), entry.getValue()));
                if (idx < demand.size() - 1) demandJson.append(",");
                idx++;
            }
            demandJson.append("}");

            String json = String.format(
                    "{\"totalConsumers\":%d,\"totalUnits\":%.1f,\"totalRevenue\":%.2f,\"totalPending\":%.2f,\"demand\":%s}",
                    consumers.size(), units, rev, pend, demandJson.toString()
            );

            sendResponse(exchange, 200, json, "application/json");
        }
    }

    // ------------------------------------------------------------------
    // CONSUMERS CRUD
    // ------------------------------------------------------------------
    private static class ConsumersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String id = params.get("id");
            String search = params.get("search");

            if (id != null) {
                Consumer c = dbHelper.getConsumerById(id);
                if (c != null) {
                    sendResponse(exchange, 200, serializeConsumer(c), "application/json");
                } else {
                    sendResponse(exchange, 404, "{}", "application/json");
                }
            } else {
                List<Consumer> list = dbHelper.getAllConsumers();
                if (search != null && !search.isEmpty()) {
                    list = list.stream().filter(c ->
                            c.getConsumerId().toLowerCase().contains(search.toLowerCase()) ||
                            c.getName().toLowerCase().contains(search.toLowerCase()) ||
                            c.getMeterNo().toLowerCase().contains(search.toLowerCase())
                    ).collect(Collectors.toList());
                }

                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < list.size(); i++) {
                    sb.append(serializeConsumer(list.get(i)));
                    if (i < list.size() - 1) sb.append(",");
                }
                sb.append("]");
                sendResponse(exchange, 200, sb.toString(), "application/json");
            }
        }
    }

    private static class AddConsumerHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String cid = getJsonVal(body, "consumerId");
            String name = getJsonVal(body, "name");
            String meter = getJsonVal(body, "meterNo");
            String addr = getJsonVal(body, "address");
            String phone = getJsonVal(body, "phone");
            String email = getJsonVal(body, "email");
            String phase = getJsonVal(body, "phase");
            String type = getJsonVal(body, "connectionType");
            String pass = getJsonVal(body, "password");

            if (meter == null || meter.isEmpty()) {
                meter = "MET" + Math.floor(100000 + Math.random() * 900000);
            }

            Consumer consumer = new Consumer(cid, name, meter, addr, phone, email, phase, type);
            if (dbHelper.registerConsumer(consumer, pass)) {
                sendResponse(exchange, 200, "{\"success\":true}", "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false,\"message\":\"Account ID or Meter is already taken.\"}", "application/json");
            }
        }
    }

    private static class UpdateConsumerHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String cid = getJsonVal(body, "consumerId");
            String name = getJsonVal(body, "name");
            String meter = getJsonVal(body, "meterNo");
            String addr = getJsonVal(body, "address");
            String phone = getJsonVal(body, "phone");
            String email = getJsonVal(body, "email");
            String phase = getJsonVal(body, "phase");
            String type = getJsonVal(body, "connectionType");

            Consumer consumer = new Consumer(cid, name, meter, addr, phone, email, phase, type);
            if (dbHelper.updateConsumer(consumer)) {
                sendResponse(exchange, 200, "{\"success\":true}", "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false}", "application/json");
            }
        }
    }

    private static class DeleteConsumerHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String id = params.get("id");
            if (id != null && dbHelper.deleteConsumer(id)) {
                sendResponse(exchange, 200, "{\"success\":true}", "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false}", "application/json");
            }
        }
    }

    private static String serializeConsumer(Consumer c) {
        return String.format(
                "{\"consumerId\":\"%s\",\"name\":\"%s\",\"meterNo\":\"%s\",\"address\":\"%s\",\"phone\":\"%s\",\"email\":\"%s\",\"phase\":\"%s\",\"connectionType\":\"%s\"}",
                esc(c.getConsumerId()), esc(c.getName()), esc(c.getMeterNo()), esc(c.getAddress()),
                esc(c.getPhone()), esc(c.getEmail()), esc(c.getPhase()), esc(c.getConnectionType())
        );
    }

    // ------------------------------------------------------------------
    // TARIFF RATES
    // ------------------------------------------------------------------
    private static class RatesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Rates dom = dbHelper.getRates("Domestic");
            Rates comm = dbHelper.getRates("Commercial");

            String json = String.format("{\"Domestic\":%s,\"Commercial\":%s}",
                    serializeRates(dom), serializeRates(comm));
            sendResponse(exchange, 200, json, "application/json");
        }
    }

    private static class SaveRatesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String type = getJsonVal(body, "connectionType");
            double s1 = Double.parseDouble(getJsonVal(body, "slab1Rate"));
            double s2 = Double.parseDouble(getJsonVal(body, "slab2Rate"));
            double s3 = Double.parseDouble(getJsonVal(body, "slab3Rate"));
            double s4 = Double.parseDouble(getJsonVal(body, "slab4Rate"));
            double fixed = Double.parseDouble(getJsonVal(body, "fixedCharge"));
            double tax = Double.parseDouble(getJsonVal(body, "taxPercent"));

            Rates r = new Rates(type, s1, s2, s3, s4, fixed, tax);
            if (dbHelper.updateRates(r)) {
                sendResponse(exchange, 200, "{\"success\":true}", "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false}", "application/json");
            }
        }
    }

    private static String serializeRates(Rates r) {
        if (r == null) return "null";
        return String.format(
                "{\"connectionType\":\"%s\",\"slab1Rate\":%.2f,\"slab2Rate\":%.2f,\"slab3Rate\":%.2f,\"slab4Rate\":%.2f,\"fixedCharge\":%.2f,\"taxPercent\":%.2f}",
                r.getConnectionType(), r.getSlab1Rate(), r.getSlab2Rate(), r.getSlab3Rate(), r.getSlab4Rate(), r.getFixedCharge(), r.getTaxPercent()
        );
    }

    // ------------------------------------------------------------------
    // BILLS OPERATIONS
    // ------------------------------------------------------------------
    private static class LatestBillHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String cid = params.get("consumerId");
            double last = dbHelper.getLatestReadingForConsumer(cid);
            sendResponse(exchange, 200, String.format("{\"latestReading\":%.1f}", last), "application/json");
        }
    }

    private static class CalculateBillHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String cid = getJsonVal(body, "consumerId");
            String month = getJsonVal(body, "month");
            int year = Integer.parseInt(getJsonVal(body, "year"));
            double prev = Double.parseDouble(getJsonVal(body, "prevReading"));
            double curr = Double.parseDouble(getJsonVal(body, "currReading"));

            Consumer c = dbHelper.getConsumerById(cid);
            Rates r = dbHelper.getRates(c.getConnectionType());
            Bill bill = Bill.calculateBill(cid, month, year, prev, curr, r);

            String receipt = buildReceiptText(bill, c, r);
            String json = String.format("{\"success\":true,\"receipt\":\"%s\"}", esc(receipt));
            sendResponse(exchange, 200, json, "application/json");
        }
    }

    private static class AddBillHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String cid = getJsonVal(body, "consumerId");
            String month = getJsonVal(body, "month");
            int year = Integer.parseInt(getJsonVal(body, "year"));
            double prev = Double.parseDouble(getJsonVal(body, "prevReading"));
            double curr = Double.parseDouble(getJsonVal(body, "currReading"));

            if (dbHelper.hasBillForPeriod(cid, month, year)) {
                sendResponse(exchange, 200, "{\"success\":false,\"message\":\"Bill duplicate detected for this month.\"}", "application/json");
                return;
            }

            Consumer c = dbHelper.getConsumerById(cid);
            Rates r = dbHelper.getRates(c.getConnectionType());
            Bill bill = Bill.calculateBill(cid, month, year, prev, curr, r);

            if (dbHelper.addBill(bill)) {
                sendResponse(exchange, 200, "{\"success\":true}", "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false,\"message\":\"Failed to generate log details.\"}", "application/json");
            }
        }
    }

    private static class ListBillsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String status = params.get("status");
            String type = params.get("type");
            String search = params.get("search");

            List<Bill> list = dbHelper.getAllBills();
            List<Bill> filtered = new ArrayList<>();

            for (Bill b : list) {
                if (status != null && !"All".equalsIgnoreCase(status) && !b.getStatus().equalsIgnoreCase(status)) {
                    continue;
                }

                Consumer c = dbHelper.getConsumerById(b.getConsumerId());
                if (c == null) continue;

                if (type != null && !"All".equalsIgnoreCase(type) && !c.getConnectionType().equalsIgnoreCase(type)) {
                    continue;
                }

                if (search != null && !search.isEmpty() &&
                        !b.getConsumerId().toLowerCase().contains(search.toLowerCase()) &&
                        !c.getName().toLowerCase().contains(search.toLowerCase())) {
                    continue;
                }
                filtered.add(b);
            }

            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < filtered.size(); i++) {
                sb.append(serializeBill(filtered.get(i)));
                if (i < filtered.size() - 1) sb.append(",");
            }
            sb.append("]");
            sendResponse(exchange, 200, sb.toString(), "application/json");
        }
    }

    private static class PayBillHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            int billId = Integer.parseInt(params.get("billId"));

            String txn = "TXN" + Math.floor(100000 + Math.random() * 900000);
            String date = LocalDate.now().toString();

            if (dbHelper.updateBillStatus(billId, "Paid", date, txn)) {
                sendResponse(exchange, 200, "{\"success\":true}", "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false}", "application/json");
            }
        }
    }

    private static class InvoiceHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            int billId = Integer.parseInt(params.get("billId"));

            Bill bill = null;
            for (Bill b : dbHelper.getAllBills()) {
                if (b.getBillId() == billId) {
                    bill = b;
                    break;
                }
            }

            if (bill != null) {
                Consumer c = dbHelper.getConsumerById(bill.getConsumerId());
                Rates r = dbHelper.getRates(c.getConnectionType());
                String receipt = buildReceiptText(bill, c, r);
                sendResponse(exchange, 200, String.format("{\"success\":true,\"receipt\":\"%s\"}", esc(receipt)), "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false}", "application/json");
            }
        }
    }

    private static class DeleteBillHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            int billId = Integer.parseInt(params.get("billId"));
            if (dbHelper.deleteBill(billId)) {
                sendResponse(exchange, 200, "{\"success\":true}", "application/json");
            } else {
                sendResponse(exchange, 200, "{\"success\":false}", "application/json");
            }
        }
    }

    private static String serializeBill(Bill b) {
        return String.format(
                "{\"billId\":%d,\"consumerId\":\"%s\",\"month\":\"%s\",\"year\":%d,\"prevReading\":%.1f,\"currReading\":%.1f,\"unitsConsumed\":%.1f,\"netAmount\":%.2f,\"tax\":%.2f,\"totalAmount\":%.2f,\"dueDate\":\"%s\",\"status\":\"%s\"}",
                b.getBillId(), b.getConsumerId(), b.getMonth(), b.getYear(), b.getPrevReading(), b.getCurrReading(),
                b.getUnitsConsumed(), b.getNetAmount(), b.getTax(), b.getTotalAmount(), b.getDueDate(), b.getStatus()
        );
    }

    // Builds a nicely aligned textual receipt
    private static String buildReceiptText(Bill bill, Consumer c, Rates rates) {
        StringBuilder breakdown = new StringBuilder();
        double units = bill.getUnitsConsumed();
        double rem = units;

        if (rem > 100) {
            breakdown.append(String.format(" - Slab 1 (0-100 units):   100.0 @ ₹%.2f = ₹%.2f\n", rates.getSlab1Rate(), 100 * rates.getSlab1Rate()));
            rem -= 100;
        } else if (rem > 0) {
            breakdown.append(String.format(" - Slab 1 (0-100 units):   %.1f @ ₹%.2f = ₹%.2f\n", rem, rates.getSlab1Rate(), rem * rates.getSlab1Rate()));
            rem = 0;
        }

        if (rem > 100) {
            breakdown.append(String.format(" - Slab 2 (101-200 units):  100.0 @ ₹%.2f = ₹%.2f\n", rates.getSlab2Rate(), 100 * rates.getSlab2Rate()));
            rem -= 100;
        } else if (rem > 0) {
            breakdown.append(String.format(" - Slab 2 (101-200 units):  %.1f @ ₹%.2f = ₹%.2f\n", rem, rates.getSlab2Rate(), rem * rates.getSlab2Rate()));
            rem = 0;
        }

        if (rem > 300) {
            breakdown.append(String.format(" - Slab 3 (201-500 units):  300.0 @ ₹%.2f = ₹%.2f\n", rates.getSlab3Rate(), 300 * rates.getSlab3Rate()));
            rem -= 300;
        } else if (rem > 0) {
            breakdown.append(String.format(" - Slab 3 (201-500 units):  %.1f @ ₹%.2f = ₹%.2f\n", rem, rates.getSlab3Rate(), rem * rates.getSlab3Rate()));
            rem = 0;
        }

        if (rem > 0) {
            breakdown.append(String.format(" - Slab 4 (Above 500 units): %.1f @ ₹%.2f = ₹%.2f\n", rem, rates.getSlab4Rate(), rem * rates.getSlab4Rate()));
        }

        String statusHeader = bill.getStatus().toUpperCase();
        if ("PAID".equalsIgnoreCase(statusHeader)) {
            statusHeader += " (Txn: " + bill.getTransactionId() + ")";
        }

        return "================================================\n" +
                "               ELECTRABILL UTILITY              \n" +
                "================================================\n" +
                "Invoice ID:      #INV-" + (bill.getBillId() > 0 ? bill.getBillId() : "PENDING") + "\n" +
                "Consumer ID:     " + c.getConsumerId() + "\n" +
                "Name:            " + c.getName() + "\n" +
                "Meter Number:    " + c.getMeterNo() + "\n" +
                "Connection:      " + c.getConnectionType() + " (" + c.getPhase() + ")\n" +
                "------------------------------------------------\n" +
                "Billing Month:   " + bill.getMonth() + " " + bill.getYear() + "\n" +
                "Due Date:        " + bill.getDueDate() + "\n" +
                "------------------------------------------------\n" +
                "Previous Reading: " + bill.getPrevReading() + " kWh\n" +
                "Current Reading:  " + bill.getCurrReading() + " kWh\n" +
                "Units Consumed:   " + bill.getUnitsConsumed() + " kWh\n" +
                "------------------------------------------------\n" +
                "Slab Rate Breakdown:\n" + breakdown.toString() +
                "------------------------------------------------\n" +
                String.format("Energy Charge:   ₹%.2f\n", bill.getNetAmount()) +
                String.format("Tax (%s%%):       ₹%.2f\n", rates.getTaxPercent(), bill.getTax()) +
                String.format("Fixed Cost:      ₹%.2f\n", rates.getFixedCharge()) +
                "================================================\n" +
                String.format("TOTAL AMOUNT:    ₹%.2f\n", bill.getTotalAmount()) +
                "================================================\n" +
                "STATUS:          " + statusHeader + "\n" +
                ("PAID".equalsIgnoreCase(bill.getStatus()) ? "Payment Date:    " + bill.getPaymentDate() + "\n" : "") +
                "================================================\n" +
                "           Thank You for Saving Energy!         \n" +
                "================================================\n";
    }

    private static class LocalDate {
        public static String now() {
            return java.time.LocalDate.now().toString();
        }
    }
}
