do $$
begin

	-- Переименование таблицы ИСТОЧНИКИ ФИНАНСИРОВАНИЯ из LGSTCS_FUNDING_SOURCE в MDM_FUNDING_SOURCE

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_funding_source')
	then

		alter table lgstcs_funding_source drop constraint if exists bk_lgstcs_funding_source_mdm_code_idx;
		alter table lgstcs_funding_source drop constraint if exists bk_lgstcs_funding_source_name_idx;
		alter table lgstcs_funding_source drop constraint if exists bk_lgstcs_funding_source_str_code_idx;

		if exists (select 1 from information_schema.tables where table_name = 'mdm_funding_source')
		then
			drop table mdm_funding_source cascade;
		end if;

		alter table lgstcs_funding_source rename to mdm_funding_source;

		alter table mdm_funding_source rename constraint lgstcs_funding_source_pkey to mdm_funding_source_pkey;

		alter table mdm_funding_source drop constraint if exists ukgsgss774105bvjj58pq32hj5n;
		alter table mdm_funding_source add constraint ukgsgss774105bvjj58pq32hj5n unique (str_code);

		alter table mdm_funding_source drop constraint if exists ukhmhabjl1wwdo5co6d5758wl2n;
		alter table mdm_funding_source add constraint ukhmhabjl1wwdo5co6d5758wl2n unique (name);

		alter table lgstcs_logisticsorder drop constraint if exists fk4xv5egd6cyq0u139cn2c01emy;
		alter table lgstcs_logisticsorder drop constraint if exists fkgb8bgjaei8wqrtvyvlq7heqx4;
		alter table lgstcs_logisticsorder add constraint fkgb8bgjaei8wqrtvyvlq7heqx4 foreign key (funding_source_id) references mdm_funding_source(id);

	end if;

end
$$
