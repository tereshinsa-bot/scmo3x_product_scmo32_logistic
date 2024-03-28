do $$
begin

	-- Переименование таблицы МЕСТА ВОЗНИКНОВЕНИЯ ЗАТРАТ из LGSTCS_MVZ в MDM_COSTCENTER

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_mvz')
	then

		alter table lgstcs_mvz drop constraint if exists bk_lgstcs_mvz_mdm_code_idx;
		alter table lgstcs_mvz drop constraint if exists bk_lgstcs_mvz_name_idx;
		alter table lgstcs_mvz drop constraint if exists bk_lgstcs_mvz_str_code_idx;

		if exists (select 1 from information_schema.tables where table_name = 'mdm_costcenter')
		then
			drop table mdm_costcenter cascade;
		end if;

		alter table lgstcs_mvz rename to mdm_costcenter;

		alter table mdm_costcenter rename constraint lgstcs_mvz_pkey to mdm_costcenter_pkey;

		alter table mdm_costcenter drop constraint if exists uk6e2gi7bbwor92qqcxtf2i0owb;
		alter table mdm_costcenter add constraint uk6e2gi7bbwor92qqcxtf2i0owb  unique (str_code);

		alter table mdm_costcenter drop constraint if exists uk1iy97dvx9fsgl46ig81ughhd3;
		alter table mdm_costcenter add constraint uk1iy97dvx9fsgl46ig81ughhd3  unique (name);

	end if;

end
$$
