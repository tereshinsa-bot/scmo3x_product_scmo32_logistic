do $$
begin

	-- Перенос значение поля МЕСТО ВОЗНИКНОВЕНИЯ ЗАТРАТ из поля MVZ_ID в поле COSTCENTER_ID
	-- таблицы ЛОГИСТИЧЕСКАЯ ЗАЯВКА (ЛОГИСТИКА) (LGSTCS_LOGISTICSORDER)

	if
		exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder' and column_name = 'mvz_id')
		and
		exists (select 1 from information_schema.columns where table_name = 'lgstcs_logisticsorder' and column_name = 'costcenter_id')
	then

		update lgstcs_logisticsorder set
			costcenter_id = mvz_id
		;

		alter table lgstcs_logisticsorder drop column if exists mvz_id cascade;

	end if;

end
$$
