do $$
begin

	-- Переименование таблицы СТАТЬИ БДР из LGSTCS_SECTION_BDR в MDM_INCOMEANDEXPENDITUREBUDGETITEM

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_section_bdr')
	then

		alter table lgstcs_section_bdr drop constraint if exists bk_lgstcs_section_bdr_code_idx;
		alter table lgstcs_section_bdr drop constraint if exists bk_lgstcs_section_bdr_codebdr_idx;
		alter table lgstcs_section_bdr drop constraint if exists bk_lgstcs_section_bdr_mdm_code_idx;
		alter table lgstcs_section_bdr drop constraint if exists bk_lgstcs_section_bdr_name_idx;

		if exists (select 1 from information_schema.tables where table_name = 'mdm_incomeandexpenditurebudgetitem')
		then
			drop table mdm_incomeandexpenditurebudgetitem cascade;
		end if;

		alter table lgstcs_section_bdr rename to mdm_incomeandexpenditurebudgetitem;

		alter table mdm_incomeandexpenditurebudgetitem rename constraint lgstcs_section_bdr_pkey to mdm_incomeandexpenditurebudgetitem_pkey;

		alter table mdm_incomeandexpenditurebudgetitem drop constraint if exists uklfu1dymcp1yemy2luxanmxbdj;
		alter table mdm_incomeandexpenditurebudgetitem add constraint uklfu1dymcp1yemy2luxanmxbdj unique (str_code);

		alter table mdm_incomeandexpenditurebudgetitem drop constraint if exists ukjvbvspur2tcnlavso2aicx1g7;
		alter table mdm_incomeandexpenditurebudgetitem add constraint ukjvbvspur2tcnlavso2aicx1g7 unique (name);

	end if;

end
$$
