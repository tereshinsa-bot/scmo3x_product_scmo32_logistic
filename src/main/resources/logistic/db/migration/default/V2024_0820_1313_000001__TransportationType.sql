do $$
begin

	-- Переименование таблицы ВИД ТРАНСПОРТА из LGSTCS_TRANSPORTATION_TYPE в MDM_TRANSPORTATION_TYPE

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_transportation_type')
		and exists (select 1 from information_schema.tables where table_name = 'mdm_transportation_type')
	then

		insert into mdm_transportation_type
			(id,created_at,created_by,mdm_code,storm_single_string,changed_at,changed_by,"version",str_code,"name","system",obsoleted,required_auto_data)
		select
			id,created_at,created_by,mdm_code,storm_single_string,changed_at,changed_by,"version",str_code,"name","system",obsoleted,required_auto_data
		from lgstcs_transportation_type
		;

		drop table lgstcs_transportation_type cascade;

	end if;

end
$$
