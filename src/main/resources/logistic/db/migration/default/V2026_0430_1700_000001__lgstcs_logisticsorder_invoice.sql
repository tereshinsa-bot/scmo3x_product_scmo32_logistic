do $$
begin
  if exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder_invoice' and column_name = 'amount_basic_currency')
    and exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder_invoice' and column_name = 'total_amount_basic_currency') then
    update lgstcs_logisticsorder_invoice i set
      amount_basic_currency = t.amount_basic_currency,
      total_amount_basic_currency = t.amount_basic_currency + round(t.amount_basic_currency * coalesce(tax.tax_rate, 0) / 100.0, coalesce(curr.places_store, 2))
    from lgstcs_logisticsorder_invoice inv
    left join mdm_tax tax on tax.id = inv.tax_id
    left join mdm_currency curr on curr.id = inv.currency_id
    left join lateral (select sp.currency_id from sys_systemparams sp limit 1) sp on true
    left join lateral (
      select
        er.*
      from mdm_exchangerates er
      where er.currencybase_id = sp.currency_id
        and er.currency_id = inv.currency_id
        and er.exchange_rate_date <= date_trunc('day', coalesce(inv.date_document, now())) + INTERVAL '1 day - 1 second'
      order by er.exchange_rate_date desc
      limit 1
    ) er on true
    left join lateral (
      select
        round(inv.amount * coalesce(er.exchange_rate, 1) / coalesce(er.ratio, 1), coalesce(curr.places_store, 2)) as amount_basic_currency
    ) t on true
   where inv.id = i.id
   ;
  end if;
end
$$
