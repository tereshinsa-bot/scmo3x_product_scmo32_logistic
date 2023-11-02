do $$
begin
  if exists (select 1 from information_schema.tables where table_name = 'lgstcs_logisticsorder_invoice')
    and exists (select 1 from information_schema.tables where table_name = 'lgstcs_logisticsorder_invoices') then
    if (select count(*) from lgstcs_logisticsorder_invoice) = 0 then
      insert into lgstcs_logisticsorder_invoice
        (id, created_at, created_by, mdm_code, storm_single_string, changed_at, changed_by, version, amount, date_document, number, currency_id, documenttype_id, logisticsorder_id, tax_id, document_number)
      select
        id, created_at, created_by, mdm_code, storm_single_string, changed_at, changed_by, version, amount, date_document, number, currency_id, documenttype_id, logisticsorder_id, tax_id, document_number
      from lgstcs_logisticsorder_invoices;
    end if;
    drop table if exists lgstcs_logisticsorder_invoices cascade;
  end if;
end
$$
