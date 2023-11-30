update jm_jobcomponent jc set
  qty_bom = case when jc.bom_level = 1 then 0 else 1 end,
  qty_demand = 1,
  qty_required = 1
where coalesce(jc.qty_bom, 0) = 0
  and exists (select 1 from dm_primarydemand pd where pd.id = jc.primarydemand_id and pd.demand_type = 'LOG')
;
update pdm_component c set
  qty = 1,
  qty_converted = 1
where coalesce(c.qty, 0) = 0
  and exists (select 1 from mdm_item i
              join mdm_itemtype it on it.id = i.itemtype_id
              where i.id = c.component_item_id and it.str_code = 'LOGISTIC_LEVERAGE')
;
insert into dm_subprimarydemand
  (created_at, created_by, for_test, qty, qty_finished, qty_rejected, unallocatable, primarydemand_id, qty_converted)
select
  now(), pd.created_by, false, 1, 0, 0, false, pd.id, 0
from dm_primarydemand pd
where pd.demand_type = 'LOG'
  and not exists (select 1 from dm_subprimarydemand where primarydemand_id = pd.id)
;