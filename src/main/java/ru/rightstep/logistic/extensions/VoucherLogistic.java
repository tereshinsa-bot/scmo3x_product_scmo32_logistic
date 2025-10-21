package ru.rightstep.logistic.extensions;

import org.springframework.context.ApplicationContext;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.ppm.VoucherLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.PropertyCodes;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mlm.JobCalendarEntity;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mlm.JobTimesheet;
import ru.rightstep.scmo.models.scmo_mlm.service.JobCalendarService;
import ru.rightstep.scmo.models.scmo_ppm.Voucher;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormFieldGroupDefMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

public class VoucherLogistic extends AbstractStormExtension<Voucher> {

  public static final String BUNDLES = "Bundles";

  @StormColumn(orderNum = 1015, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = Bundle.class,
        backFilterJS = "bf().eqUnq('!voucherId', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = BUNDLES)
  @StormLang(ru = "Пакеты", en = "Bundles")
  public String bundles;

  @StormColumn(orderNum = 600)
  @StormLang(ru = "Код имущества", en = "Property code")
  @StormEntityRef(lazyLinkTo = PropertyCodes.class)
  public Long propertyCode_id;


  @Override
  public void overrideGroupDefs(List<StormFieldGroupDefMeta> baseGroupList, UserBase usr, Long id, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideGroupDefs(baseGroupList, usr, id, colSearch, contextWp);
    StormFieldGroupDefMeta groupMeta = new StormFieldGroupDefMeta();
    groupMeta.setGroupName(BUNDLES);
    groupMeta.setGroupLabel("Пакеты");
    groupMeta.setType(StormFieldGroupDef.GroupType.TAB);
    groupMeta.setOrderNum(1015);
    baseGroupList.add(groupMeta);
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "contractor_id":
        mef.lookup_columns = "str_code,name,is_logistic";
        mef.back_filter_js = "bf().eqUnq('!is_logistic', true).endBf";
        break;
    }
  }

  @Override
  public void validateBeforeSave(StormEntity model, EntityBase entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(model, entity, locale, context, em, appContext, usr);
    Voucher voucher = (Voucher) model;
    VoucherEntity voucherEn = (VoucherEntity) entity;

    if (model.isJustCreated && model.externalCols.get("propertyCode_id") == null) {
      Long propertyCodeId = em
        .createQuery("select e.id from PropertyCodesEntity e where e.defaultValue = true", Long.class)
        .setMaxResults(1).getResultStream().findAny().orElse(null);
      model.externalCols.put("propertyCode_id", propertyCodeId);
    }

    if (model.isJustCreated ||
      !Objects.equals(voucher.docsPackageDate, voucherEn.getDocsPackageDate()) ||
      !Objects.equals(voucher.voucherApprovalActualDate, voucherEn.getVoucherApprovalActualDate()) ||
      !Objects.equals(voucher.processingForeman_id, voucherEn.getProcessingForeman() != null ? voucherEn.getProcessingForeman().getId() : null)
    ) {

      List<JobTimesheet> jobTimesheets = null;
      if (voucher.processingForeman_id != null && (voucher.docsPackageDate != null || voucher.voucherApprovalActualDate != null)) {
        MlmNodeEntity mlmNode = Optional
          .ofNullable(em.find(EmployeeEntity.class, voucher.processingForeman_id))
          .map(EmployeeEntity::getMlmNode).orElse(null);
        if (mlmNode != null) {
          JobCalendarEntity jobCalendar = mlmNode.getJobcalendarInh();
          if (jobCalendar != null) {
          jobTimesheets = getJobCalendarService().getTimeSheet(jobCalendar.getId(), null, mlmNode.getId());
          }
        }
      }
      if (voucher.docsPackageDate != null && voucher.processingForeman_id != null) {
        int actAgreePer = 0;
        if (voucher.contract_id != null) {
          actAgreePer = Optional.ofNullable(em.find(ContractEntity.class, voucher.contract_id)).map(ContractEntity::getActAgreePer).orElse(0);
        }
        voucher.voucherAcceptanceDueDate = calcDate(jobTimesheets, voucher.docsPackageDate, actAgreePer);
      } else {
        voucher.voucherAcceptanceDueDate = null;
      }
      if (voucher.voucherApprovalActualDate != null && voucher.processingForeman_id != null) {
        int actPayPer = 0;
        if (voucher.contract_id != null) {
          actPayPer = Optional.ofNullable(em.find(ContractEntity.class, voucher.contract_id)).map(ContractEntity::getActPayPer).orElse(0);
        }
        voucher.paymentDueDate = calcDate(jobTimesheets, voucher.voucherApprovalActualDate, actPayPer);
      } else {
        voucher.paymentDueDate = null;
      }
    }
  }

  private static LocalDateTime calcDate(List<JobTimesheet> jobTimesheets, LocalDateTime date, int workdays) {
    if (jobTimesheets == null || date == null) {
      return null;
    }
    return jobTimesheets.stream()
      .map(s -> s.date.toLocalDate())
      .filter(d -> d.isAfter(date.toLocalDate()))
      .distinct().sorted()
      .limit(workdays)
      .max(LocalDate::compareTo).orElse(date.toLocalDate()).atStartOfDay();

  }

  private static JobCalendarService getJobCalendarService() {
    return Storm.getBean(JobCalendarService.class);
  }

  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return VoucherLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "voucher";
  }

}
