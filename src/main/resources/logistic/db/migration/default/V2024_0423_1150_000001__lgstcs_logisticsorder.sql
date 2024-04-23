do $$
begin
  update lgstcs_logisticsorder lo set
    customer_contact_id = u.employee_id
  from dm_primarydemand pd
  join adm_user u on u.id = pd.created_by
  where pd.id = lo.id
    and u.employee_id is not null
    and lo.customer_contact_id is null;
end
$$
