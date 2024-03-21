do $$
begin
	if exists (select 1 from information_schema.columns where table_name = 'lgstcs_servicetype' and column_name = 'leverage_type') then
		update lgstcs_servicetype set leverage_type = 'CUSTOMS' where str_code = 'CUSTOMS_CLEARANCE';
		update lgstcs_servicetype set leverage_type = 'MULTIPURPOSE' where str_code = 'INSURANCE';
		update lgstcs_servicetype set leverage_type = 'TRANSPORT' where str_code = 'INTERNATIONAL_TRANSPORTATION';
		update lgstcs_servicetype set leverage_type = 'TRANSPORT' where str_code = 'RF_TRANSPORTATION';
		update lgstcs_servicetype set leverage_type = 'STORING' where str_code = 'STORING';
		update lgstcs_servicetype set leverage_type = 'MULTIPURPOSE' where str_code = 'MULTIPURPOSE_HAUL_ROUTE';
	end if;
end
$$

