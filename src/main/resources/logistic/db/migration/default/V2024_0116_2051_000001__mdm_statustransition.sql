do $$
begin
  update jm_change_jobleverage_status_action a
    set status_transition_id = null
  where exists (select 1 from mdm_statustransition t
                join mdm_status s on s.id in (t.status_from_id, t.status_to_id)
                where t.entity_name = 'JOBSTEPLOG'
                  and s.str_code in ('ENROUTE', 'UNREADY', 'STORING', 'SHIPMENT', 'DELIVERED')
                  and t.id = a.status_transition_id)
  ;
  delete from mdm_statustransition t
  where entity_name = 'JOBSTEPLOG'
    and exists (select 1 from mdm_status
                where str_code in ('ENROUTE', 'UNREADY', 'STORING', 'SHIPMENT', 'DELIVERED')
                  and id in (t.status_from_id, t.status_to_id))
  ;
  delete from mdm_statustransition
  where entity_name = 'JOBSTEPLOG'
    and status_from_id = status_to_id
  ;
end
$$
