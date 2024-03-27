do $$
begin

	-- Переименование таблицы ОБЪЕКТЫ АНАЛИТИЧЕСКОГО УЧЕТА из LGSTCS_ANALYTICAL_OBJECT в MDM_ANALYTICAL_OBJECT

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_analytical_object')
	then

		alter table lgstcs_analytical_object drop constraint if exists bk_lgstcs_analytical_object_mdm_code_idx;
		alter table lgstcs_analytical_object drop constraint if exists bk_lgstcs_analytical_object_name_idx;
		alter table lgstcs_analytical_object drop constraint if exists bk_lgstcs_analytical_object_str_code_idx;

		if exists (select 1 from information_schema.tables where table_name = 'mdm_analytical_object')
		then
			drop table mdm_analytical_object cascade;
		end if;

		alter table lgstcs_analytical_object rename to mdm_analytical_object;

		alter table mdm_analytical_object rename constraint lgstcs_analytical_object_pkey to mdm_analytical_object_pkey;

		alter table mdm_analytical_object drop constraint if exists uk2cuj9ytr0cbi7s5moochomvl3;
		alter table mdm_analytical_object add constraint uk2cuj9ytr0cbi7s5moochomvl3 unique (str_code);

		alter table mdm_analytical_object drop constraint if exists ukhugm8ovc8p3okw4viiip4tv5h;
		alter table mdm_analytical_object add constraint ukhugm8ovc8p3okw4viiip4tv5h unique (name);

		alter table lgstcs_logisticsorder drop constraint if exists fk3o2qgs2q2qqij8mk3396oy11l;
		alter table lgstcs_logisticsorder drop constraint if exists fkf8jvyf23m5bvftiuyy40poq79;
		alter table lgstcs_logisticsorder add constraint fkf8jvyf23m5bvftiuyy40poq79 foreign key (analytical_object_id) references mdm_analytical_object(id);

	end if;

end
$$
