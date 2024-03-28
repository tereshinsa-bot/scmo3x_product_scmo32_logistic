do $$
begin

  if exists(select 1 from information_schema.columns where table_name='lgstcs_delivery_objective' and column_name='obsoleted')
  then
    update lgstcs_delivery_objective set obsoleted = false
    where obsoleted is null;

    ALTER TABLE public.lgstcs_delivery_objective ALTER COLUMN obsoleted SET NOT NULL;
  end if;

  if exists(select 1 from information_schema.columns where table_name='lgstcs_goods_owner' and column_name='obsoleted')
  then
    update lgstcs_goods_owner set obsoleted = false
    where obsoleted is null;

    ALTER TABLE public.lgstcs_goods_owner ALTER COLUMN obsoleted SET NOT NULL;
  end if;

end
$$
