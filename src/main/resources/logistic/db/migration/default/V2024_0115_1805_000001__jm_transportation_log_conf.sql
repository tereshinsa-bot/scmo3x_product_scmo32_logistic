do $$
begin
  update jm_transportation_log_conf set
    status_mode = 'TO_LAUNCH'
  where status_mode is null;
end
$$
