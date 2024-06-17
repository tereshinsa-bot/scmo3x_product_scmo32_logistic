do $$
begin
  if exists (select 1 from information_schema.tables where table_name = 'jm_jobcomponentlogistic')
    and exists (select 1 from information_schema.columns where table_name = 'jm_jobcomponentlogistic' and column_name = 'document_id') then
    update jm_jobcomponentlogistic set document_id = null;
  end if;
end
$$
