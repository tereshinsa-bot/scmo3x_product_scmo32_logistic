do $$
begin
  update jm_jobstep js
    set status_id = sn.id
  from mdm_status so
  join lateral (select id from mdm_status
                 where str_code in ('APPROVED', 'COMPLETED', 'NEW', 'PROCESSING', 'HALTED', 'WAITING', 'OBSOLETE')
                   and is_approved = so.is_approved
                   and is_approving = so.is_approving
                   and is_closed = so.is_closed
                   and is_completed = so.is_completed
                   and is_new = so.is_new
                   and is_processing = so.is_processing
                   and is_stopped = so.is_stopped
                 limit 1) sn on true
  where so.id = js.status_id
    and so.str_code not in ('APPROVED', 'COMPLETED', 'NEW', 'PROCESSING', 'HALTED', 'WAITING', 'OBSOLETE')
  ;
end
$$
