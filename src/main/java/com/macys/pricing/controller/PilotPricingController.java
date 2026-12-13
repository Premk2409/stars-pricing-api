package com.macys.pricing.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/pilot/v1/pricing")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
@Tag(name = "PIM Pricing BQ Pilot APIs", description = "Endpoints for 2-table model (PIM Catalog Master + BigQuery Price Snapshot)")
public class PilotPricingController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/upc/{upcNumber}")
    @Operation(summary = "Get single UPC timeline (Yesterday, Today, Future 30-day schedule)",
               description = "Bypasses legacy engine calculations using read-optimized UPC_PRICE_SNAPSHOT joined with CATALOG_ITEM_MASTER")
    public ResponseEntity<Map<String, Object>> getUpcTimeline(
            @Parameter(description = "UPC Barcode number", example = "070625891234")
            @PathVariable String upcNumber,
            @Parameter(description = "Location / Channel Number (875 for MCOM, 959 for BCOM)", example = "875")
            @RequestParam(defaultValue = "875") int location) {

        String division = (location == 959) ? "BCOM" : "MCOM";

        // 1. Fetch PIM Catalog Metadata
        List<Map<String, Object>> catalogRows = jdbcTemplate.queryForList(
                "SELECT upc_nbr, product_id, colorway_id, color_name, brand_name, tenant_code " +
                "FROM catalog_item_master " +
                "WHERE upc_nbr = ? AND tenant_code = ?",
                upcNumber, division);

        if (catalogRows.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> cat = catalogRows.get(0);

        // 2. Query 30-day forward timeline from UPC_PRICE_SNAPSHOT
        List<Map<String, Object>> snapshots = jdbcTemplate.queryForList(
                "SELECT price_type, event_id, event_name, first_ticket_price, best_price, prior_price, " +
                "       display_code, start_ts, end_ts, sale_value " +
                "FROM upc_price_snapshot " +
                "WHERE sku_upc_nbr = ? AND loc_nbr = ? AND active_flag = 'Y' " +
                "ORDER BY start_ts ASC",
                upcNumber, location);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("upcNumber", upcNumber);
        response.put("productId", cat.get("product_id"));
        response.put("colorwayId", cat.get("colorway_id"));
        response.put("colorName", cat.get("color_name"));
        response.put("location", location);
        response.put("division", division);
        response.put("brand", cat.get("brand_name"));

        Timestamp now = Timestamp.from(Instant.now());
        Map<String, Object> yesterday = null;
        Map<String, Object> today = null;
        List<Map<String, Object>> future = new ArrayList<>();

        BigDecimal ticketPrice = BigDecimal.valueOf(120.00);

        for (Map<String, Object> row : snapshots) {
            Timestamp startTs = (Timestamp) row.get("start_ts");
            Timestamp endTs = (Timestamp) row.get("end_ts");
            if (row.get("first_ticket_price") != null) {
                ticketPrice = (BigDecimal) row.get("first_ticket_price");
            }

            if (endTs != null && endTs.before(now)) {
                // Past / Yesterday
                yesterday = new LinkedHashMap<>();
                yesterday.put("retail", row.get("best_price"));
                yesterday.put("priceType", row.get("price_type"));
                yesterday.put("eventName", row.get("event_name"));
                yesterday.put("effectiveDate", startTs.toInstant().toString());
            } else if (startTs.before(now) && (endTs == null || endTs.after(now))) {
                // Present / Today (Active)
                today = new LinkedHashMap<>();
                today.put("retail", row.get("best_price"));
                today.put("priceType", row.get("price_type"));
                today.put("eventNumber", row.get("event_id"));
                today.put("eventName", row.get("event_name"));
                today.put("saleValue", row.get("sale_value") != null ? row.get("sale_value") + "% Off" : null);
                today.put("displayCode", row.get("display_code"));
                today.put("effectiveFrom", startTs.toInstant().toString());
                today.put("effectiveTo", endTs != null ? endTs.toInstant().toString() : null);
            } else if (startTs.after(now)) {
                // Future Schedule
                Map<String, Object> fut = new LinkedHashMap<>();
                fut.put("retail", row.get("best_price"));
                fut.put("priceType", row.get("price_type"));
                fut.put("eventNumber", row.get("event_id"));
                fut.put("eventName", row.get("event_name"));
                fut.put("saleValue", row.get("sale_value") != null ? row.get("sale_value") + "% Off" : null);
                fut.put("displayCode", row.get("display_code"));
                fut.put("effectiveFrom", startTs.toInstant().toString());
                fut.put("effectiveTo", endTs != null ? endTs.toInstant().toString() : null);
                future.add(fut);
            }
        }

        response.put("originalTicketPrice", ticketPrice);
        response.put("yesterday", yesterday);
        response.put("today", today);
        response.put("future", future);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/product/{productId}")
    @Operation(summary = "Get dynamic Product Master Style roll-up with price range detection",
               description = "Dynamically aggregates child UPCs to detect clearance price ranges ($59.99 - $89.99) and colorway divergence")
    public ResponseEntity<Map<String, Object>> getProductRollup(
            @Parameter(description = "Product Master Style ID", example = "560825")
            @PathVariable Long productId,
            @Parameter(description = "Location / Channel Number (875 for MCOM, 959 for BCOM)", example = "875")
            @RequestParam(defaultValue = "875") int location) {

        String division = (location == 959) ? "BCOM" : "MCOM";

        // Query active prices joined with catalog hierarchy
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT m.product_id, m.colorway_id, m.color_name, m.brand_name, m.upc_nbr, " +
                "       p.price_type, p.event_id, p.event_name, p.first_ticket_price, p.best_price " +
                "FROM catalog_item_master m " +
                "JOIN upc_price_snapshot p " +
                "  ON p.sku_upc_nbr = m.upc_nbr AND p.division = m.tenant_code " +
                "WHERE m.product_id = ? AND m.tenant_code = ? AND p.loc_nbr = ? AND p.active_flag = 'Y' " +
                "  AND p.start_ts <= NOW() AND (p.end_ts > NOW() OR p.end_ts IS NULL) " +
                "ORDER BY m.colorway_id ASC, m.upc_nbr ASC",
                productId, division, location);

        if (rows.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        String brand = (String) rows.get(0).get("brand_name");

        BigDecimal minRetail = null;
        BigDecimal maxRetail = null;
        BigDecimal ticketPrice = (BigDecimal) rows.get(0).get("first_ticket_price");

        Map<Long, Map<String, Object>> colorwayMap = new LinkedHashMap<>();

        for (Map<String, Object> r : rows) {
            BigDecimal price = (BigDecimal) r.get("best_price");
            if (minRetail == null || price.compareTo(minRetail) < 0) minRetail = price;
            if (maxRetail == null || price.compareTo(maxRetail) > 0) maxRetail = price;

            Long cwId = ((Number) r.get("colorway_id")).longValue();
            if (!colorwayMap.containsKey(cwId)) {
                Map<String, Object> cw = new LinkedHashMap<>();
                cw.put("colorwayId", cwId);
                cw.put("colorName", r.get("color_name"));
                cw.put("todayRetail", price);
                cw.put("priceType", r.get("price_type"));
                cw.put("eventName", r.get("event_name"));
                colorwayMap.put(cwId, cw);
            }
        }

        boolean hasPriceRange = minRetail != null && maxRetail != null && minRetail.compareTo(maxRetail) != 0;
        String displayPrice = hasPriceRange 
                ? "$" + minRetail.setScale(2, RoundingMode.HALF_UP) + " - $" + maxRetail.setScale(2, RoundingMode.HALF_UP)
                : "$" + (minRetail != null ? minRetail.setScale(2, RoundingMode.HALF_UP) : "0.00");

        Map<String, Object> todaySummary = new LinkedHashMap<>();
        todaySummary.put("originalTicket", ticketPrice);
        todaySummary.put("hasPriceRange", hasPriceRange);
        todaySummary.put("retailMin", minRetail);
        todaySummary.put("retailMax", maxRetail);
        todaySummary.put("displayPrice", displayPrice);
        todaySummary.put("dominantPriceType", hasPriceRange ? "MULTI" : rows.get(0).get("price_type"));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("productId", productId);
        response.put("location", location);
        response.put("division", division);
        response.put("brand", brand);
        response.put("totalChildUpcs", rows.size());
        response.put("todaySummary", todaySummary);
        response.put("colorwaySummaries", new ArrayList<>(colorwayMap.values()));

        return ResponseEntity.ok(response);
    }
}
