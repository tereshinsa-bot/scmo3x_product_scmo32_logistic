do $$
begin
  update jm_jobstep js
    set status_id = sn.id
  from mdm_status so
  join lateral (select id from mdm_status
                 where str_code in ('NEW', 'APPROVING', 'APPROVED', 'COMPLETED', 'PROCESSING', 'STOPPED', 'OBSOLETE')
                   and is_approved = so.is_approved
                   and is_approving = so.is_approving
                   and is_closed = so.is_closed
                   and is_completed = so.is_completed
                   and is_new = so.is_new
                   and is_processing = so.is_processing
                   and is_stopped = so.is_stopped
                   and (so.str_code = 'HALTED'and str_code = 'STOPPED' or so.str_code != 'HALTED')
                 limit 1) sn on true
  where so.id = js.status_id
    and so.str_code not in ('NEW', 'APPROVING', 'APPROVED', 'COMPLETED', 'PROCESSING', 'STOPPED', 'OBSOLETE')
  ;
  update jm_change_jobleverage_status_action a
    set status_transition_id = stn.id
  from mdm_statustransition sto
  join mdm_status so on so.id = sto.status_from_id
  left join lateral (select id from mdm_status
                 where str_code in ('NEW', 'APPROVING', 'APPROVED', 'COMPLETED', 'PROCESSING', 'STOPPED', 'OBSOLETE')
                   and is_approved = so.is_approved
                   and is_approving = so.is_approving
                   and is_closed = so.is_closed
                   and is_completed = so.is_completed
                   and is_new = so.is_new
                   and is_processing = so.is_processing
                   and is_stopped = so.is_stopped
                   and (so.str_code = 'HALTED'and str_code = 'STOPPED' or so.str_code != 'HALTED')
                 limit 1) sn on true
  left join mdm_statustransition stn on stn.status_to_id = sto.status_to_id and stn.status_from_id = sn.id
  where sto.id = a.status_transition_id
    and sto.entity_name = 'JOBSTEPLOG'
    and stn.entity_name = 'JOBSTEPLOG'
    and so.str_code in ('HALTED', 'WAITING')
  ;
  update jm_change_jobleverage_status_action a
    set status_transition_id = stn.id
  from mdm_statustransition sto
  join mdm_status so on so.id = sto.status_to_id
  left join lateral (select id from mdm_status
                 where str_code in ('NEW', 'APPROVING', 'APPROVED', 'COMPLETED', 'PROCESSING', 'STOPPED', 'OBSOLETE')
                   and is_approved = so.is_approved
                   and is_approving = so.is_approving
                   and is_closed = so.is_closed
                   and is_completed = so.is_completed
                   and is_new = so.is_new
                   and is_processing = so.is_processing
                   and is_stopped = so.is_stopped
                   and (so.str_code = 'HALTED'and str_code = 'STOPPED' or so.str_code != 'HALTED')
                 limit 1) sn on true
  left join mdm_statustransition stn on stn.status_from_id = sto.status_from_id and stn.status_to_id = sn.id
  where sto.id = a.status_transition_id
    and sto.entity_name = 'JOBSTEPLOG'
    and stn.entity_name = 'JOBSTEPLOG'
    and so.str_code in ('HALTED', 'WAITING')
  ;
  --Сбросить флаг system, будет установлен в InitLogisticData
  update mdm_statustransition set
    system = false
  where entity_name = 'JOBSTEPLOG'
    and system = true
  ;
end
$$
