do $$
begin

	-- Переименование таблицы СТАТЬИ БДР из LGSTCS_SECTION_BDR в MDM_INCOMEANDEXPENDITUREBUDGETITEM

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_section_bdr')
	then
		if exists (select 1 from information_schema.tables where table_name = 'mdm_incomeandexpenditurebudgetitem')
		then
			drop table mdm_incomeandexpenditurebudgetitem cascade;
		end if;
		alter table lgstcs_section_bdr rename to mdm_incomeandexpenditurebudgetitem;
	end if;

end
$$
