do $$
begin

	-- Переименование таблицы СТАТЬИ БДДС из LGSTCS_BDDS в MDM_CASHFLOWBIDGETITEM

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_bdds')
	then

		alter table lgstcs_bdds drop constraint if exists bk_lgstcs_bdds_mdm_code_idx;
		alter table lgstcs_bdds drop constraint if exists bk_lgstcs_bdds_name_idx;
		alter table lgstcs_bdds drop constraint if exists bk_lgstcs_bdds_str_code_idx;

		if exists (select 1 from information_schema.tables where table_name = 'mdm_cashflowbidgetitem')
		then
			drop table mdm_cashflowbidgetitem cascade;
		end if;

		alter table lgstcs_bdds rename to mdm_cashflowbidgetitem;

		alter table mdm_cashflowbidgetitem rename constraint lgstcs_bdds_pkey to mdm_cashflowbidgetitem_pkey;

		alter table mdm_cashflowbidgetitem drop constraint if exists uk9k2075f1a6ojitccmnqoy00n7;
		alter table mdm_cashflowbidgetitem add constraint uk9k2075f1a6ojitccmnqoy00n7 unique (str_code);

		alter table mdm_cashflowbidgetitem drop constraint if exists uk45ymffhpnj9o3mhm90eqdefp;
		alter table mdm_cashflowbidgetitem add constraint uk45ymffhpnj9o3mhm90eqdefp unique (name);

	end if;

end
$$
