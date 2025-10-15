package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.annotations.OverrideBean;
import ru.rightstep.logistic.domain.entity.ppm.VoucherLogisticEntity;
import ru.rightstep.logistic.models.scmo_rpt.service.models.MatchingStampLogisticApprovalModel;
import ru.rightstep.logistic.models.scmo_rpt.service.models.MatchingStampLogisticModel;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.TaxEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.models.scmo_mdm.FundingSource;
import ru.rightstep.scmo.models.scmo_mdm.GovernmentContract;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_ppm.Voucher;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.MatchingStampReportService;
import ru.rightstep.scmo.models.scmo_rpt.service.models.MatchingStampModel;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.FinanceHelper;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service(MatchingStampLogisticReportService.RPT_CODE)
@OverrideBean(MatchingStampReportService.RPT_CODE)
public class MatchingStampLogisticReportService extends MatchingStampReportService {

  public static final String RPT_CODE = "MatchingStampLogistic";

  @Autowired
  protected IEmployeeService empService;

  @Override
  protected List<? extends MatchingStampModel> makeReportData(ScmoReport scmoReport, Map<String, Object> params, Long usrId) {
    Long id = (Long) params.get("id");
    if (id == null) {
      return null;
    }

    VoucherEntity voucherEntity = entityManager.find(VoucherEntity.class, id);
    Voucher voucher = Voucher.findByID(Voucher.class, id);

    if (voucherEntity == null || voucher == null) {
      return null;
    }

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    List<MatchingStampLogisticModel> data = new ArrayList<>();
    ContractEntity contract = voucherEntity.getContract();

    TaxEntity tax = contract != null ? contract.getTax() : null;
    BigDecimal taxAmount = null;
    BigDecimal total_amount = voucher.totalAmount;
    SystemParams systemParams = SystemParams.obtainRO();
    CurrencyEntity currency = contract != null && contract.getCurrency() != null ? contract.getCurrency() : entityManager.find(CurrencyEntity.class, systemParams.currency_id);
    if (tax != null && currency != null) {
      taxAmount = FinanceHelper.calcTax(total_amount, false, tax.getTaxRate(), BigDecimal.ONE, currency.getPlacesStore());
    }

    FundingSource fundingSource = getFundingSource(voucher);
    GovernmentContract governmentContract = getGovernmentContract(voucher);
    String projectClassificationCode = getProjectClassificationCode(voucher);
    String fSource = String.format("%s%s", fundingSource != null ? fundingSource.presentAsSingleString() : "", governmentContract != null ? " " + governmentContract.presentAsSingleString() : "");

    VoucherLogisticEntity voucherLogisticEntity = entityManager
      .createQuery("select e from VoucherLogisticEntity e where e.voucher.id = :voucherId", VoucherLogisticEntity.class)
      .setParameter("voucherId", id)
      .setMaxResults(1).getResultStream().findAny().orElse(null);

    MatchingStampLogisticModel model = new MatchingStampLogisticModel();
    if (voucher.processingForeman_id != null) {
      Employee employee = Employee.findByIDRO(Employee.class, voucher.processingForeman_id);
      if (employee != null && employee.mlm_node_id != null) {
        MlmNode mlmNode = MlmNode.findByIDRO(MlmNode.class, employee.mlm_node_id);
        if (mlmNode != null && mlmNode.site_id != null) {
          Site site = Site.findByIDRO(Site.class, mlmNode.site_id);
          if (site != null && site.contractor_id != null)
            model.setApproval(entityManager.createQuery("select new " + MatchingStampLogisticApprovalModel.class.getName() + "(a.name, c) " +
                        "from ApprovalEntity a " +
                        "join a.contractorContact c " +
                        "where a.objectEntity.moduleName = 'scmo_ppm' and a.objectEntity.entityName = 'Voucher'" +
                        " and a.contractorContact.contractor.id = :contractor " +
                        "order by a.orderNum"
                    , MatchingStampLogisticApprovalModel.class)
                .setParameter("contractor", site.contractor_id)
                .getResultList());
        }
      }
      Long foremanUserId = empService.getUserByEmployee(voucher.processingForeman_id);
      if (foremanUserId != null) model.setForemanProcessorPhone(entityManager.find(UserEntity.class, foremanUserId).getPhone());
    }
    model.setStr_codeExt(voucher.contractorVoucher != null ? voucher.contractorVoucher : "");
    model.setVoucherDateExt(voucher.contractorVoucherDate != null ? formatter.format(voucher.contractorVoucherDate) : "");
    model.setContract(contract != null ? contract.getCode() : "");
    model.setContractDate(contract != null && contract.getContractDate() != null ? formatter.format(contract.getContractDate()) : "");
    model.setContractor(voucherEntity.getContractor() != null ? voucherEntity.getContractor().getStormSingleString() : "");
    model.setContractorYak(contract != null && contract.getSite() != null && contract.getSite().getContractor() != null ? contract.getSite().getContractor().getStormSingleString() : "");
    model.setTotalAmount(total_amount != null ? decimalFormatter.format(total_amount) : decimalFormatter.format(BigDecimal.ZERO));
    model.setTax(taxAmount != null ? decimalFormatter.format(taxAmount) : decimalFormatter.format(BigDecimal.ZERO));
    model.setForemanProcessor(voucherEntity.getProcessingForeman() != null ? voucherEntity.getProcessingForeman().getStormSingleString() : null);
    model.setCashflowBidgetItem(voucherEntity.getCashflowbidgetitem() != null ? voucherEntity.getCashflowbidgetitem().getCode() : null);
    model.setCostcenter(voucherEntity.getCostcenter() != null ? voucherEntity.getCostcenter().getCode() : null);
    model.setProgramClassification(projectClassificationCode);
    model.setAnalyticalObject(voucherEntity.getAnalyticalObject() != null ? voucherEntity.getAnalyticalObject().getCode() : null);
    model.setFundingSource(fSource);
    model.setCode(getCode(id));
    model.setPropertyCode(voucherLogisticEntity != null && voucherLogisticEntity.getPropertyCode() != null ? voucherLogisticEntity.getPropertyCode().getCode() : null);

    data.add(model);

    return data;
  }

  protected FundingSource getFundingSource(Voucher voucher) {
    return StormEntity.findByID(FundingSource.class, voucher.fundingSource_id);
  }

  protected GovernmentContract getGovernmentContract(Voucher voucher) {
    return StormEntity.findByID(GovernmentContract.class, voucher.governmentContract_id);
  }

  protected String getProjectClassificationCode(Voucher voucher) {
    return StormEntity.byIDRO(Classifier.class, voucher.projectClassification_id).map(c -> c.code).orElse(null);
  }

  protected String getCode(Long id) {
    return null;
  }
}
