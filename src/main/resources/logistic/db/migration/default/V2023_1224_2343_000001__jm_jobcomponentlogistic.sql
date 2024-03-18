do $$
begin
  if exists (select 1 from information_schema.tables where table_name = 'jm_jobcomponentlogistic') then
    update jm_jobcomponentlogistic set extension_type = 'LEVERAGE' where calculation_rule is null;
  end if;
end
$$