do $$
begin

	-- Переименование таблицы ЖУРНАЛ ПЛАТЕЖЕЙ из LGSTCS_PAYMENTSCHEDULELOGISTIC в PPM_PAYMENTSCHEDULE_LOGISTIC

	if exists (select 1 from information_schema.tables where table_name = 'lgstcs_paymentschedulelogistic')
	then

		alter table lgstcs_paymentschedulelogistic drop constraint if exists bk_lgstcs_paymentschedulelogistic_mdm_code_idx;

		if exists (select 1 from information_schema.tables where table_name = 'ppm_paymentschedule_logistic')
		then
			drop table ppm_paymentschedule_logistic cascade;
		end if;

		alter table lgstcs_paymentschedulelogistic rename to ppm_paymentschedule_logistic;

		alter table ppm_paymentschedule_logistic rename constraint lgstcs_paymentschedulelogistic_pkey to ppm_paymentschedule_logistic_pkey;

		alter table ppm_paymentschedule_logistic drop constraint if exists ukfbe4fk593c8t2footgefp2cxv;
		alter table ppm_paymentschedule_logistic add constraint ukfbe4fk593c8t2footgefp2cxv unique (paymentschedule_id);

	end if;

end
$$
