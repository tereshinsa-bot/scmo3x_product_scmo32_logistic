do $$
begin
  if exists (select 1 from information_schema.tables where table_name = 'lgstcs_insurance')
    and not exists (select 1 from lgstcs_insurance) then
      insert into lgstcs_insurance
        (created_at, version, storm_single_string, str_code, name)
      values
        (now(), 0, 'Бордеро', 'BORDEREAU', 'Бордеро'),
        (now(), 0, 'Полис 100%', 'POLICY_100', 'Полис 100%'),
        (now(), 0, 'Полис 110%', 'POLICY_110', 'Полис 110%');
  end if;

  if exists (select 1 from information_schema.tables where table_name = 'lgstcs_shipping_reason')
    and not exists (select 1 from lgstcs_shipping_reason) then
      insert into lgstcs_shipping_reason
        (created_at, version, storm_single_string, str_code, name)
      values
        (now(), 0, 'Серия', 'SERIES', 'Серия'),
        (now(), 0, 'ППО', 'PPO', 'ППО'),
        (now(), 0, 'Отправка в ремонт', 'REPAIR_SEND', 'Отправка в ремонт'),
        (now(), 0, 'Возврат из ремонта', 'REPAIR_RETURN', 'Возврат из ремонта');
  end if;

  if exists (select 1 from information_schema.tables where table_name = 'lgstcs_insurance')
    and exists (select 1 from information_schema.tables where table_name = 'lgstcs_shipping_reason')
    and exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder' and column_name = 'insurance_str')
    and exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder' and column_name = 'insurance_id')
    and exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder' and column_name = 'basis')
    and exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder' and column_name = 'shipping_reason_id') then
      update lgstcs_logisticsorder lo set
        insurance_id = coalesce(insurance_id, (select id from lgstcs_insurance where str_code = lo.insurance_str)),
        shipping_reason_id = coalesce(shipping_reason_id, (select id from lgstcs_shipping_reason where str_code = lo.basis))
      where insurance_id is null or shipping_reason_id is null;
  end if;

  alter table if exists lgstcs_logisticsorder drop column if exists insurance_str cascade;
  alter table if exists lgstcs_logisticsorder drop column if exists basis cascade;
end
$$
