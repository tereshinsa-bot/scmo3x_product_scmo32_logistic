do $$
begin
  if exists (select 1 from information_schema.tables where table_name = 'pdm_routerevisionlogistic')
    and exists (select 1 from information_schema.columns where table_name = 'pdm_routerevisionlogistic' and column_name = 'servicetype_id') then
      update mdm_itemlogistic il set
        servicetype_id = coalesce(il.servicetype_id, rrl.servicetype_id),
        shipper_id = coalesce(il.shipper_id, rrl.shipper_id),
        shipper_address_id = coalesce(il.shipper_address_id, rrl.shipper_address_id),
        receiver_id = coalesce(il.receiver_id, rrl.receiver_id),
        receiver_address_id = coalesce(il.receiver_address_id, rrl.receiver_address_id)
      from pdm_routerevisionlogistic rrl
      join pdm_routerevision rr on rr.id = rrl.revision_id
      join pdm_route r on r.id = rr.route_id
      where il.item_id = r.item_id;
  end if;

  alter table if exists pdm_routerevisionlogistic drop column if exists servicetype_id cascade;
  alter table if exists pdm_routerevisionlogistic drop column if exists shipper_id cascade;
  alter table if exists pdm_routerevisionlogistic drop column if exists shipper_address_id cascade;
  alter table if exists pdm_routerevisionlogistic drop column if exists receiver_id cascade;
  alter table if exists pdm_routerevisionlogistic drop column if exists receiver_address_id cascade;
  alter table if exists mdm_itemlogistic drop column if exists foreman_id cascade;
  alter table if exists mdm_itemlogistic drop column if exists contractor_id cascade;
  alter table if exists mdm_itemlogistic drop column if exists contract_id cascade;
end
$$
