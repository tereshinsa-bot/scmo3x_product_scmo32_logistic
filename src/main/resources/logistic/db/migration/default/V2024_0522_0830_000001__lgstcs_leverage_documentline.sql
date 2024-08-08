do $$
begin
  if exists (select 1 from information_schema.columns where table_name = 'jm_jobcomponentlogistic' and column_name = 'document_id') then
    insert into lgstcs_leverage_documentline
      (created_at, version, storm_single_string, document_id, jobcomponentlogistic_id)
    select
      now(), 0, null, document_id, jcl.id
    from jm_jobcomponentlogistic jcl
    where jcl.document_id is not null
      and not exists (select 1 from lgstcs_leverage_documentline where document_id = jcl.document_id and jobcomponentlogistic_id = jcl.id)
    ;
  end if;
end
$$
