do $$
begin
	update lgstcs_order_type set
		str_code = 'URGENT'
	where str_code = 'UNPLANNED';

	if exists (select 1 from information_schema.columns where table_name='lgstcs_order_type' and column_name='number') then
		update lgstcs_order_type set
			number = 1
		where str_code = 'PLANNED'
		;
		update lgstcs_order_type set
			number = 2
		where str_code = 'EMERGENCY'
		;
		update lgstcs_order_type set
			number = 3
		where str_code = 'URGENT'
		;
	end if;
end
$$

