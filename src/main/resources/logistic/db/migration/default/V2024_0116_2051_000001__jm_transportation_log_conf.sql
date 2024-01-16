do $$
begin
  update jm_transportation_log_conf set
    doc_closed_mode = 'NOT_CLOSED'
  where doc_closed_mode is null;
end
$$
