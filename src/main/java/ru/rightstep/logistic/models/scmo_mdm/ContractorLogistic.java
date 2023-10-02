package ru.rightstep.logistic.models.scmo_mdm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.mdm.ContractorLogisticEntity;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;

import java.time.LocalDateTime;

import static ru.rightstep.scmo.models.scmo_mdm.Contractor.*;

public class ContractorLogistic extends AbstractStormExtension<Contractor> {

  @StormColumn(orderNum = 75, useOnEdit = false)
  @StormLang(ru = "Дата снятия с учета", en = "Date off")
  @StormJPA("dateOff")
  public LocalDateTime date_off;

  @StormColumn(orderNum = 171)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Ответственный от Корпорации", en = "Responsible from FRC")
  @StormEntityRef(lazyLinkTo = Employee.class/*TODO, backFilterJS = "bf().eq('!frc_id', O.frc_id).endBf"*/)
  public Long responsible_id;

  @StormColumn(orderNum = 172)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Холдинг", en = "Holding")
  @StormEntityRef(lazyLinkTo = Contractor.class)
  public Long holding_id;

  @StormColumn(orderNum = 173)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Идентификационный код поставщика", en = "Supplier Identification Code")
  @StormJPA("supplierCode")
  public String supplier_code;

  @StormColumn(orderNum = 174)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "ИКП", en = "Individual supplier code")
  public String isc;


  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return ContractorLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "contractor";
  }

}
