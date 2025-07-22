package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.annotations.OverrideBean;
import ru.rightstep.logistic.domain.entity.ppm.VoucherLogisticEntity;
import ru.rightstep.logistic.models.scmo_rpt.service.models.MatchingStampLogisticModel;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.TaxEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.FundingSource;
import ru.rightstep.scmo.models.scmo_mdm.GovernmentContract;
import ru.rightstep.scmo.models.scmo_ppm.Voucher;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.MatchingStampReportService;
import ru.rightstep.scmo.models.scmo_rpt.service.models.MatchingStampModel;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.utils.FinanceHelper;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
    Long foremanUserId = voucher.processingForeman_id != null ? empService.getUserByEmployee(voucher.processingForeman_id) : null;
    UserEntity foremanUser = (foremanUserId == null) ? null : entityManager.find(UserEntity.class, foremanUserId);
    FundingSource fundingSource = voucher.fundingSource_id != null ? FundingSource.findByID(FundingSource.class, voucher.fundingSource_id) : null;
    GovernmentContract governmentContract = voucher.governmentContract_id != null ? GovernmentContract.findByID(GovernmentContract.class, voucher.governmentContract_id) : null;
    String fSource = String.format("%s%s", fundingSource != null ? fundingSource.presentAsSingleString() : "", governmentContract != null ? " " + governmentContract.presentAsSingleString() : "");

    VoucherLogisticEntity voucherLogisticEntity = entityManager
      .createQuery("select e from VoucherLogisticEntity e where e.voucher.id = :voucherId", VoucherLogisticEntity.class)
      .setParameter("voucherId", id)
      .setMaxResults(1).getResultStream().findAny().orElse(null);

    MatchingStampLogisticModel model = new MatchingStampLogisticModel();
    model.setStr_codeExt(voucher.contractorVoucher != null ? voucher.contractorVoucher : "");
    model.setVoucherDateExt(voucher.contractorVoucherDate != null ? formatter.format(voucher.contractorVoucherDate) : "");
    model.setContract(contract != null ? contract.getStormSingleString() : "");
    model.setContractDate(contract != null && contract.getContractDate() != null ? formatter.format(contract.getContractDate()) : "");
    model.setContractor(voucherEntity.getContractor() != null ? voucherEntity.getContractor().getStormSingleString() : "");
    model.setContractorYak(contract != null && contract.getSite() != null && contract.getSite().getContractor() != null ? contract.getSite().getContractor().getStormSingleString() : "");
    model.setTotalAmount(total_amount != null ? total_amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
    model.setTax(taxAmount != null ? taxAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
    model.setForemanProcessor(voucherEntity.getProcessingForeman() != null ? voucherEntity.getProcessingForeman().getStormSingleString() : null);
    model.setForemanProcessorPhone(foremanUser != null ? foremanUser.getPhone() : null);
    model.setCashflowBidgetItem(voucherEntity.getCashflowbidgetitem() != null ? voucherEntity.getCashflowbidgetitem().getStormSingleString() : null);
    model.setCostcenter(voucherEntity.getCostcenter() != null ? voucherEntity.getCostcenter().getStormSingleString() : null);
    model.setProgramClassification(voucherEntity.getProgramClassification() != null ? voucherEntity.getProgramClassification().getStormSingleString() : null);
    model.setAnalyticalObject(voucherEntity.getAnalyticalObject() != null ? voucherEntity.getAnalyticalObject().getStormSingleString() : null);
    model.setFundingSource(fSource);
    model.setPropertyCode(voucherLogisticEntity != null && voucherLogisticEntity.getPropertyCode() != null ? voucherLogisticEntity.getPropertyCode().getCode() : null);

    data.add(model);

    return data;
  }
}
