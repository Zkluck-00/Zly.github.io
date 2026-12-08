package com.zly.business;

import com.zly.user.UserAccount;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.sql.Timestamp;
import java.math.BigDecimal;
import java.util.*;
import static com.zly.business.BusinessRules.*;

@Service
public class ReportService {
  private final JdbcTemplate db;

  public ReportService(JdbcTemplate db) {
    this.db = db;
  }

  private boolean admin(UserAccount u) {
    return "ADMIN".equals(u.getRole());
  }

  private static Timestamp start(LocalDate d) {
    return Timestamp.from(d.atStartOfDay(LIMA).toInstant());
  }

  @Transactional(readOnly = true)
  public Map<String, Object> report(LocalDate from, LocalDate to, UserAccount u) {
    LocalDate today = LocalDate.now(LIMA);
    if (from == null)
      from = today.withDayOfMonth(1);
    if (to == null)
      to = today;
    if (to.isBefore(from) || from.plusYears(1).isBefore(to))
      throw bad("Selecciona un rango de hasta un año.");
    boolean all = admin(u);
    Object[] args = { start(from), start(to.plusDays(1)), all, u.getId() };
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("from", from);
    result.put("to", to);
    var sale = db.queryForMap(
        "select count(*) sales,coalesce(sum(total),0) revenue from sales where sold_at>=? and sold_at<? and (? or seller_id=?)",
        args);
    var refunds = db.queryForMap(
        "select count(*) refunds,coalesce(sum(r.total),0) refunded from zly_returns r join sales s on s.id=r.sale_id where r.created_at>=? and r.created_at<? and (? or s.seller_id=?)",
        args);
    var summary = new LinkedHashMap<String, Object>();
    summary.putAll(sale);
    summary.putAll(refunds);
    summary.put("net_revenue", decimal(sale.get("revenue")).subtract(decimal(refunds.get("refunded"))));
    BigDecimal count = decimal(sale.get("sales"));
    summary.put("average_ticket",
        count.signum() == 0 ? ZERO : decimal(sale.get("revenue")).divide(count, 2, java.math.RoundingMode.HALF_UP));
    result.put("daily",
        db.queryForList(
            """
                select t.report_date AS "day", sum(t.revenue) AS revenue, sum(t.refund) AS refunded, sum(t.revenue-t.refund) AS net from (
                select (s.sold_at::timestamptz at time zone 'America/Lima')::date AS report_date, sum(s.total) AS revenue, 0::numeric AS refund from sales s where s.sold_at>=? and s.sold_at<? and (? or s.seller_id=?) group by 1
                union all select (r.created_at at time zone 'America/Lima')::date, 0::numeric, sum(r.total) from zly_returns r join sales s on s.id=r.sale_id where r.created_at>=? and r.created_at<? and (? or s.seller_id=?) group by 1
                ) t group by t.report_date order by t.report_date
                """,
            args[0], args[1], args[2], args[3], args[0], args[1], args[2], args[3]));
    result.put("payments",
        db.queryForList(
            """
                select method,sum(revenue) revenue,sum(refund) refunded,sum(revenue-refund) net from (
                select sp.payment_method method,sum(sp.amount) revenue,0::numeric refund from sale_payments sp join sales s on s.id=sp.sale_id where s.sold_at>=? and s.sold_at<? and (? or s.seller_id=?) group by 1
                union all select rp.payment_method,0::numeric,sum(rp.amount) from zly_return_payments rp join zly_returns r on r.id=rp.return_id join sales s on s.id=r.sale_id where r.created_at>=? and r.created_at<? and (? or s.seller_id=?) group by 1
                ) t group by method order by method
                """,
            args[0], args[1], args[2], args[3], args[0], args[1], args[2], args[3]));
    result.put("top_products", db.queryForList(
        "select si.product_id,max(si.product_name) product_name,sum(si.quantity) quantity,sum(si.subtotal) revenue from sale_items si join sales s on s.id=si.sale_id where s.sold_at>=? and s.sold_at<? and (? or s.seller_id=?) group by si.product_id order by revenue desc limit 20",
        args));
    if (all) {
      var cost = db.queryForMap(
          """
              select coalesce(sum(case when si.cost_snapshot is not null then round(si.cost_snapshot*si.quantity,2) else 0 end),0) known_cost,
              coalesce(sum(case when si.cost_snapshot is not null then si.subtotal else 0 end),0) known_revenue,
              count(*) filter(where si.cost_snapshot is null) unknown_lines
              from sale_items si join sales s on s.id=si.sale_id where s.sold_at>=? and s.sold_at<?
              """,
          args[0], args[1]);
      var returnedCost = db.queryForMap(
          """
              select coalesce(sum(case when si.cost_snapshot is not null and ri.restock then coalesce(ri.cost_reversal,0) else 0 end),0) reversed_cost,
              coalesce(sum(case when si.cost_snapshot is not null then ri.amount else 0 end),0) known_refunds,count(*) filter(where si.cost_snapshot is null) unknown_return_lines
              from zly_return_items ri join zly_returns r on r.id=ri.return_id join sale_items si on si.id=ri.sale_item_id where r.created_at>=? and r.created_at<?
              """,
          args[0], args[1]);
      summary.putAll(cost);
      summary.putAll(returnedCost);
      summary.put("known_gross_profit", decimal(cost.get("known_revenue")).subtract(decimal(cost.get("known_cost")))
          .subtract(decimal(returnedCost.get("known_refunds"))).add(decimal(returnedCost.get("reversed_cost"))));
      summary.putAll(db.queryForMap(
          "select count(*) filter(where active) active_products,count(*) filter(where active and stock<=minimum_stock) low_stock_count,coalesce(sum(round(stock*cost_price,2)) filter(where active and cost_price is not null),0) inventory_value,count(*) filter(where active and cost_price is null and stock>0) unknown_stock_cost from products"));
      summary.put("purchase_total", db.queryForObject(
          "select coalesce(sum(total),0) from zly_purchases where status='RECEIVED' and received_at>=? and received_at<?",
          BigDecimal.class, args[0], args[1]));
      result.put("low_stock", db.queryForList(
          "select id,sku,name,stock,minimum_stock,unit_name from products where active and stock<=minimum_stock order by stock asc,name limit 50"));
      result.put("sellers", db.queryForList(
          "select u.id,u.name,count(s.id) sales,coalesce(sum(s.total),0) revenue from users u join sales s on s.seller_id=u.id where s.sold_at>=? and s.sold_at<? group by u.id,u.name order by revenue desc limit 50",
          args[0], args[1]));
      result.put("categories", db.queryForList(
          "select p.category,sum(si.subtotal) revenue from sale_items si join sales s on s.id=si.sale_id join products p on p.id=si.product_id where s.sold_at>=? and s.sold_at<? group by p.category order by revenue desc limit 50",
          args[0], args[1]));
      result.put("cash", db.queryForList(
          "select c.id,u.name seller_name,c.opened_at,c.closed_at,c.expected_amount,c.counted_amount,c.counted_amount-c.expected_amount difference from zly_cash_sessions c join users u on u.id=c.user_id where c.opened_at>=? and c.opened_at<? order by c.id desc limit 100",
          args[0], args[1]));
      result.put("purchases", db.queryForList(
          "select p.id,s.name supplier_name,p.received_at,p.document,p.total from zly_purchases p join zly_suppliers s on s.id=p.supplier_id where p.status='RECEIVED' and p.received_at>=? and p.received_at<? order by p.id desc limit 100",
          args[0], args[1]));
      result.put("returns", db.queryForList(
          "select id,sale_id,created_at,total,reason from zly_returns where created_at>=? and created_at<? order by id desc limit 100",
          args[0], args[1]));
    }
    result.put("summary", summary);
    return result;
  }
}