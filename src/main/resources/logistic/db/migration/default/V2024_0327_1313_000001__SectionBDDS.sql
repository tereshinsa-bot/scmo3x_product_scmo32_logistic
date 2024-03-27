do $$
begin

	-- Переименование таблицы СТАТЬИ БДДС из LGSTCS_BDDS в MDM_CASHFLOWBIDGETITEM

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_bdds')
	then
		if exists (select 1 from information_schema.tables where table_name = 'mdm_cashflowbidgetitem')
		then
			drop table mdm_cashflowbidgetitem cascade;
		end if;
		alter table lgstcs_bdds rename to mdm_cashflowbidgetitem;
	end if;

end
$$
