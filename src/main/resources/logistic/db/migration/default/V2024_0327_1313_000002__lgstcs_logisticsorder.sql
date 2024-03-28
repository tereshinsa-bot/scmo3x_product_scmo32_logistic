do $$
begin

	-- Перенос значение поля СТАТЬЯ БДДС из поля SECTION_BDDS_ID в поле CASHFLOWBIDGETITEM_ID
	-- таблицы ЛОГИСТИЧЕСКАЯ ЗАЯВКА (ЛОГИСТИКА) (LGSTCS_LOGISTICSORDER)

	if
		exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder' and column_name = 'section_bdds_id')
		and
		exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder' and column_name = 'cashflowbidgetitem_id')
	then

		update lgstcs_logisticsorder set
			cashflowbidgetitem_id = section_bdds_id
		;

		alter table lgstcs_logisticsorder drop column if exists section_bdds_id cascade;

	end if;

end
$$
