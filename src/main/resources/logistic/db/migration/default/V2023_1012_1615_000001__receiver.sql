do
$$
  begin
    update lgstcs_logisticsorder_conf set
      receiver_id = reciever_id;
    update lgstcs_logisticsorder set
      receiver_id = reciever_id,
      receiver_contact_id = reciever_contact_id;
    alter table if exists lgstcs_logisticsorder_conf drop column if exists reciever_id cascade;
    alter table if exists lgstcs_logisticsorder drop column if exists reciever_id cascade;
    alter table if exists lgstcs_logisticsorder drop column if exists reciever_contact_id cascade;
    exception
        when undefined_column then
 end;
$$;
