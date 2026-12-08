package com.verified.fix.client.web;

import com.verified.fix.client.fix.FixApi;
import com.verified.fix.client.fix.FixConnection;
import com.verified.fix.client.store.OrderRecord;
import com.verified.fix.client.store.OrderStore;
import com.verified.fix.client.store.ReplyStore;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Small local REST API. Every call sends a FIX request and answers {"requestId":..., "status":"SENT"}.
 * The answer from the server is read with GET /api/replies, and order states with GET /api/orders.
 * No login yet: it listens on localhost only.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Verified FIX client", description = "Sends FIX requests; read the answers with GET /api/replies")
public class ClientController {

    private final FixApi api;
    private final FixConnection connection;
    private final OrderStore orders;
    private final ReplyStore replies;

    public ClientController(FixApi api, FixConnection connection, OrderStore orders, ReplyStore replies) {
        this.api = api;
        this.connection = connection;
        this.orders = orders;
        this.replies = replies;
    }

    private static Map<String, String> sent(String requestId) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("requestId", requestId);
        m.put("status", "SENT");
        return m;
    }

    /** Returns whether the client is logged on to the FIX server. */
    @GetMapping("/status")
    @Operation(summary = "Is the client logged on?", description = "Returns {\"loggedOn\": true} when the FIX session to the server is logged on.")
    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("loggedOn", connection.isLoggedOn());
        return m;
    }

    // ----- market data -----
    /** Asks the server for the list of assets. */
    @PostMapping("/assets")
    @Operation(summary = "List assets", description = "Asks the server for all tradable assets. The answer arrives in /api/replies.")
    public Map<String, String> assets() throws Exception { return sent(api.assets()); }

    /** Asks the server for the details of one symbol and currency pair. */
    @PostMapping("/assetPair")
    @Operation(summary = "Pool of a pair", description = "Asks for the pool (pool id, fee, minimum price) of a symbol and currency pair.")
    public Map<String, String> assetPair(@RequestParam @Parameter(description = "Security symbol", example = "NCL") String symbol, @RequestParam @Parameter(description = "Currency symbol", example = "USDC") String currency)
            throws Exception { return sent(api.assetPair(symbol, currency)); }

    /** Asks the server for the latest price of a symbol. */
    @PostMapping("/ticker")
    @Operation(summary = "Latest price", description = "Asks for the details and latest price of one symbol.")
    public Map<String, String> ticker(@RequestParam @Parameter(description = "Security symbol", example = "NCL") String symbol) throws Exception {
        return sent(api.ticker(symbol));
    }

    /** Asks the server for the order book of a pool. */
    @PostMapping("/orderBook")
    @Operation(summary = "Order book", description = "Asks for the bids and offers of a pool.")
    public Map<String, String> orderBook(@RequestParam @Parameter(description = "Security symbol", example = "NCL") String symbol, @RequestParam @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId)
            throws Exception { return sent(api.orderBook(symbol, poolId)); }

    // ----- queries -----
    /** Asks the server for the status of one order. */
    @PostMapping("/order")
    @Operation(summary = "One order", description = "Asks for the status of one order by its reference.")
    public Map<String, String> order(@RequestParam @Parameter(description = "Order reference (0x...), the OrderID (37) of the open order", example = "0x282bc6b334145362a781056e4e2d13388983eb5c59c486a180e759656116c9a3") String orderRef) throws Exception {
        return sent(api.order(orderRef));
    }

    /** Asks the server for the open orders of an account in a pool. */
    @PostMapping("/openOrders")
    @Operation(summary = "Open orders", description = "Asks for the open orders of an account in a pool.")
    public Map<String, String> openOrders(@RequestParam @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId, @RequestParam @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account)
            throws Exception { return sent(api.openOrders(poolId, account)); }

    /** Asks the server for the closed orders of an account in a pool. */
    @PostMapping("/closedOrders")
    @Operation(summary = "Closed orders", description = "Asks for the closed orders (matched, cancelled, refunded, allotted) of an account in a pool. A matched secondary order can then be claimed.")
    public Map<String, String> closedOrders(@RequestParam @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId, @RequestParam @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account)
            throws Exception { return sent(api.closedOrders(poolId, account)); }

    /** Asks the server for the executed trades of an account in a pool. */
    @PostMapping("/trades")
    @Operation(summary = "Executed trades", description = "Asks for the executed trades of an account in a pool.")
    public Map<String, String> trades(@RequestParam @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId, @RequestParam @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account)
            throws Exception { return sent(api.trades(poolId, account)); }

    /** Asks the server for one executed trade. */
    @PostMapping("/trade")
    @Operation(summary = "One trade", description = "Asks for one executed trade by its id.")
    public Map<String, String> trade(@RequestParam @Parameter(description = "Trade id", example = "0x73009e7b0d6ef8cceced467d962b38fb94af984a969825444a3859036f14961d") String tradeId) throws Exception {
        return sent(api.trade(tradeId));
    }

    /** Asks the server for the balance of an account. */
    @PostMapping("/accountBalance")
    @Operation(summary = "Account balance", description = "Asks for the balances of an account. With poolId it shows the security, the currency, the pool token and the ETH for gas.")
    public Map<String, String> accountBalance(@RequestParam @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account,
                                              @RequestParam(required = false) @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId) throws Exception {
        return sent(api.accountBalance(account, poolId));
    }

    /** Asks the server for the trade balance of an account. */
    @PostMapping("/tradeBalance")
    @Operation(summary = "Positions", description = "Asks for the securities held by an account, with quantity and value.")
    public Map<String, String> tradeBalance(@RequestParam @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account) throws Exception {
        return sent(api.tradeBalance(account));
    }

    // ----- order entry -----
    /** Sends a new order (Buy or Sell) to the server. */
    @PostMapping("/orders/new")
    @Operation(summary = "New order", description = "Sends a new Buy or Sell order. With price it is a limit order, without price a market order. The server answers twice: Pending New, then New (open) or Rejected.")
    public Map<String, String> newOrder(@RequestParam @Parameter(description = "Buy or Sell (text, not 1 or 2)", example = "Buy") String side, @RequestParam @Parameter(description = "Security symbol", example = "NCL") String symbol,
                                        @RequestParam @Parameter(description = "Currency symbol", example = "USDC") String currency, @RequestParam @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId,
                                        @RequestParam @Parameter(description = "Order quantity as text, e.g. 1 (minimum 1 on the NCL pool)", example = "1") String qty,
                                        @RequestParam(required = false) @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account,
                                        @RequestParam(required = false) @Parameter(description = "Limit price. Leave out for a market order", example = "0.5") String price) throws Exception {
        Map<String, String> m = sent(api.newOrder(side, symbol, currency, poolId, qty, account, price));
        m.put("clOrdID", m.get("requestId"));
        return m;
    }

    /** Sends a request to claim a matched order. */
    @PostMapping("/orders/claim")
    @Operation(summary = "Claim a matched order", description = "Claims the tokens of a matched secondary-pool order (one time only). qty is the quantity of the original order.")
    public Map<String, String> claim(@RequestParam @Parameter(description = "Order reference (0x...), the OrderID (37) of the open order", example = "0x282bc6b334145362a781056e4e2d13388983eb5c59c486a180e759656116c9a3") String orderRef, @RequestParam @Parameter(description = "Security symbol", example = "NCL") String symbol,
                                     @RequestParam @Parameter(description = "Currency symbol", example = "USDC") String currency, @RequestParam @Parameter(description = "Buy or Sell (text, not 1 or 2)", example = "Buy") String side,
                                     @RequestParam @Parameter(description = "Order quantity as text, e.g. 1 (minimum 1 on the NCL pool)", example = "1") String qty, @RequestParam @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId,
                                     @RequestParam(required = false) @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account) throws Exception {
        return sent(api.claimOrder(orderRef, symbol, currency, side, qty, poolId, account));
    }

    /** Sends a request to change the price of an open order. */
    @PostMapping("/orders/edit")
    @Operation(summary = "Change an open order", description = "Changes price and/or quantity of an open limit order. If only the price changes, the server cancels the order and places a new one, so the OrderID changes. Raising the quantity is not supported by the vendor yet.")
    public Map<String, String> edit(@RequestParam @Parameter(description = "Order reference (0x...), the OrderID (37) of the open order", example = "0x282bc6b334145362a781056e4e2d13388983eb5c59c486a180e759656116c9a3") String orderRef, @RequestParam @Parameter(description = "Security symbol", example = "NCL") String symbol,
                                    @RequestParam @Parameter(description = "Currency symbol", example = "USDC") String currency, @RequestParam @Parameter(description = "Buy or Sell (text, not 1 or 2)", example = "Buy") String side,
                                    @RequestParam @Parameter(description = "Order quantity as text, e.g. 1 (minimum 1 on the NCL pool)", example = "1") String qty, @RequestParam @Parameter(description = "Limit price. Leave out for a market order", example = "0.5") String price,
                                    @RequestParam(required = false) @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId,
                                    @RequestParam(required = false) @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account) throws Exception {
        return sent(api.editOrder(orderRef, symbol, currency, side, qty, price, poolId, account));
    }

    /** Sends a request to cancel an open order. */
    @PostMapping("/orders/cancel")
    @Operation(summary = "Cancel an open order", description = "Cancels an open order. Works on any open order.")
    public Map<String, String> cancel(@RequestParam @Parameter(description = "Order reference (0x...), the OrderID (37) of the open order", example = "0x282bc6b334145362a781056e4e2d13388983eb5c59c486a180e759656116c9a3") String orderRef, @RequestParam @Parameter(description = "Security symbol", example = "NCL") String symbol,
                                      @RequestParam @Parameter(description = "Currency symbol", example = "USDC") String currency, @RequestParam @Parameter(description = "Buy or Sell (text, not 1 or 2)", example = "Buy") String side,
                                      @RequestParam @Parameter(description = "Order quantity as text, e.g. 1 (minimum 1 on the NCL pool)", example = "1") String qty,
                                      @RequestParam(required = false) @Parameter(description = "Pool id (0x...), see assetPair or assets", example = "0xe8e25206c44c5ffb1c6b5e303db71e924fd3979f000000000000000000000310") String poolId,
                                      @RequestParam(required = false) @Parameter(description = "Trading account (vendor id), e.g. Tst-0011133", example = "Tst-0011133") String account) throws Exception {
        return sent(api.cancelOrder(orderRef, symbol, currency, side, qty, poolId, account));
    }

    // ----- results -----
    /** Returns all orders known to the client, newest first. */
    @GetMapping("/orders")
    @Operation(summary = "All orders", description = "Returns all orders known to the client, newest first.")
    public List<OrderRecord> orders() { return orders.all(); }

    /** Returns one order by its client order id, or 404 if unknown. */
    @GetMapping("/orders/{clOrdId}")
    @Operation(summary = "One order by client id", description = "Returns one order by its client order id, or 404 if unknown.")
    public ResponseEntity<OrderRecord> order1(@PathVariable @Parameter(description = "Client order id (ClOrdID), e.g. CL-1796400366636", example = "CL-1796400366636") String clOrdId) {
        OrderRecord r = orders.get(clOrdId);
        return r == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(r);
    }

    /** Returns the messages received from the server after the given number. */
    @GetMapping("/replies")
    @Operation(summary = "Server replies", description = "Returns the messages received from the server with a number higher than 'after'. Orders are answered after 10 to 30 seconds. If the client was restarted, the numbering starts again at 1.")
    public List<ReplyStore.Reply> replies(@RequestParam(defaultValue = "0") @Parameter(description = "Return only replies with a number higher than this; 0 returns all", example = "0") long after) {
        return replies.since(after);
    }

    /** Turns any exception into a JSON error response. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> error(Exception e) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("status", "ERROR");
        m.put("message", String.valueOf(e.getMessage()));
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(m);
    }
}
