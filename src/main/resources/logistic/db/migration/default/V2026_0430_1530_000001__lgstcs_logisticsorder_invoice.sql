do $$
begin
  if exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder_invoice' and column_name = 'total_amount') then
    update lgstcs_logisticsorder_invoice i set
      total_amount = inv.amount + round(inv.amount * coalesce(tax.tax_rate, 0) / 100.0, coalesce(curr.places_store, 2))
    from lgstcs_logisticsorder_invoice inv
    left join mdm_tax tax on tax.id = inv.tax_id
    left join mdm_currency curr on curr.id = inv.currency_id
    where inv.id = i.id
      and inv.amount is not null
      and inv.total_amount is null
    ;
  end if;
end
$$
