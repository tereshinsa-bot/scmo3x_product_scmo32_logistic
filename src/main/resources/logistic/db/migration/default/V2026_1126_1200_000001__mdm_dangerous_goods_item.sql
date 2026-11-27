/* Паспорта безопасности: ТМЦ из mdm_dangerous_goods.item_id переносится в таблицу связи mdm_dangerous_goods_item */
do $$
begin
	if exists(select 1 from information_schema.columns where table_name = 'mdm_dangerous_goods' and column_name = 'item_id')
		and exists(select 1 from information_schema.tables where table_name = 'mdm_dangerous_goods_item')
	then
		insert into mdm_dangerous_goods_item (dangerous_goods_id, item_id)
		select dg.id, dg.item_id
		from mdm_dangerous_goods dg
		where dg.item_id is not null
		on conflict do nothing;

		alter table mdm_dangerous_goods drop column item_id;
	end if;
end
$$
