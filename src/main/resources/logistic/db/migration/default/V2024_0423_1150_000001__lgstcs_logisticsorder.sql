do $$
begin
  if exists (select 1 from information_schema.columns where table_schema = 'public' and table_name = 'adm_user' and column_name = 'employee_id') then
    update lgstcs_logisticsorder lo set
      customer_contact_id = u.employee_id
    from dm_primarydemand pd
    join adm_user u on u.id = pd.created_by
    where pd.id = lo.id
      and u.employee_id is not null
      and lo.customer_contact_id is null;
  elsif exists (select 1 from information_schema.columns where table_schema = 'public' and table_name = 'adm_user' and column_name = 'personrole_id') then
    update lgstcs_logisticsorder lo set
      customer_contact_id = u.personrole_id
    from dm_primarydemand pd
    join adm_user u on u.id = pd.created_by
    where pd.id = lo.id
      and u.personrole_id is not null
      and lo.customer_contact_id is null;
  end if;
end
$$;
