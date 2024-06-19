do $$
begin

	-- Переименование таблицы ТРАНСПОРТ СОБСТВЕННЫЙ (lgstcs_own_transport) в ТРАНСПОРТ (lgstcs_transport_fleet)

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_own_transport')
		and exists (select 1 from information_schema.tables where table_name = 'lgstcs_transport_fleet')
	then

		insert into lgstcs_transport_fleet
			(id, created_at, created_by, mdm_code, storm_single_string, changed_at, changed_by, "version", str_code, "name", "system", description, obsoleted, vrc)
		select
			id, created_at, created_by, mdm_code, storm_single_string, changed_at, changed_by, "version", str_code, "name", "system", description, obsoleted, vrc
		from lgstcs_own_transport
		;

		drop table lgstcs_own_transport cascade;

	end if;

end
$$
