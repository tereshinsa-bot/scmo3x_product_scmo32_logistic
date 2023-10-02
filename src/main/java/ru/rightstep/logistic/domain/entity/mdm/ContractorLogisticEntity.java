package ru.rightstep.logistic.domain.entity.mdm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="mdm_contractorlogistic",
        uniqueConstraints = @UniqueConstraint(columnNames = "contractor_id"))
public class ContractorLogisticEntity extends EntityBase {

  @OneToOne(fetch = FetchType.LAZY)
  private ContractorEntity contractor; //Референс на основную сущность

  @Column(name = "date_off")
  private LocalDateTime dateOff; //Дата снятия с учета

  @ManyToOne(fetch=FetchType.LAZY)
  private EmployeeEntity responsible; //Ответственный от Корпорации

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity holding; //Холдинг

  @Column(name="supplier_code")
  private String supplierCode;  //Идентификационный код поставщика

  private String isc;  //Индивидуальный код поставщика


  public ContractorEntity getContractor() {
    return contractor;
  }

  public void setContractor(ContractorEntity contractor) {
    this.contractor = contractor;
  }

  public LocalDateTime getDateOff() {
    return dateOff;
  }

  public void setDateOff(LocalDateTime dateOff) {
    this.dateOff = dateOff;
  }

  public EmployeeEntity getResponsible() {
    return responsible;
  }

  public void setResponsible(EmployeeEntity responsible) {
    this.responsible = responsible;
  }

  public ContractorEntity getHolding() {
    return holding;
  }

  public void setHolding(ContractorEntity holding) {
    this.holding = holding;
  }

  public String getSupplierCode() {
    return supplierCode;
  }

  public void setSupplierCode(String supplierCode) {
    this.supplierCode = supplierCode;
  }

  public String getIsc() {
    return isc;
  }

  public void setIsc(String isc) {
    this.isc = isc;
  }

}
