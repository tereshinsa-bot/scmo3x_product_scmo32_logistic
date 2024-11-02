package ru.rightstep.logistic.models.scmo_lgstcs;

import com.google.common.collect.Lists;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.TransportationTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IMasterModel;
import ru.rightstep.scmo.storm.meta.StormMasterStepMeta;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@StormLang(ru = "Запуск в работу с консолидацией", en = "Create and consolidate transportation documents")
public class CreateTransportationDocumentModal extends StormEntityModal<Long> implements IMasterModel {

  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Выполнить", "Execute");
  }

//  @StormColumn(useOnTable = false)
//  public Boolean disableExecute = false;
//
//
//  @Override
//  public StormEntity initModalRecord(List<? extends StormEntity> parentRecords, UserBase usr, Locale locale) {
//    CreateTransportationDocumentModal model = (CreateTransportationDocumentModal) super.initModalRecord(parentRecords, usr, locale);
//    IDataSource ds = Storm.getBean(IDataSource.class);
//    if (parentRecords != null) {
//      model.disableExecute = parentRecords.stream()
//        .map(m -> ((TransportationLog) m).status_id).filter(Objects::nonNull)
//        .anyMatch(id -> ds.executeInCommonTransaction((em, l) -> {
//          StatusEntity status = em.find(StatusEntity.class, id);
//          return status == null || !status.getIsApproving();
//        }, null));
//    }
//    return model;
//  }

  @Override
  protected Long convertParentData(StormEntity parentRec) {
    TransportationLog transportationLog = (TransportationLog) parentRec;
    return transportationLog.id;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(new StormAction<CreateTransportationDocumentModal>(
                                EXECUTE_ACTION,
                                new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION))
                              ) {
                                @Override
                                protected ResponseEntity<?> execute(CreateTransportationDocumentModal model, UserBase usr) {
                                  JobLeverageService jobLeverageService = Storm.getBean(JobLeverageService.class);
                                  try {
                                    List<Long> documentIds = obtainParentData(model._parentData, Long.class, usr);
                                    List<TransportationLog> models = TransportationLog.asList(TransportationLog.class, usr, "", new Search().in("!id", documentIds));
                                    jobLeverageService.createTransportationDocuments(models, usr);
                                    return BaseController.ok();
                                  } catch (Exception e) {
                                    log.error(e.getLocalizedMessage(), e);
                                    ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
                                    return BaseController.internalServerError(usr, false, aex);
                                  }
                                }
                              }
    );
  }

/* Так не работает
  @Override
  public List<String> getDisabledActions() {
    List<String> disabledActions = new ArrayList<>(super.getDisabledActions());
    if (this.disableExecute) {
      disabledActions.add(EXECUTE_ACTION);
    }
    return disabledActions;
  }
*/

  @Override
  public List<StormMasterStepMeta> getStepConfig() {
    List<StormMasterStepMeta> steps = new ArrayList<>();

    String description = "Проверка по суммарным показателям тарных мест по объему и весу выполнена.";

    JobLeverageService leverageService = Storm.getBean(JobLeverageService.class);
    List<Long> leverageIds = obtainParentData(this._parentData, Long.class, null);
    List<TransportationLog> tls = leverageIds.stream()
            .map(id -> TransportationLog.findByID(TransportationLog.class, id))
            .collect(Collectors.toList());
    List<Long> loIds = tls.stream()
            .map(transportationLog -> transportationLog.logisticsorder_id)
            .collect(Collectors.toList());
    List<LogisticsOrderPackagesEntity> packs = Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) ->
            entityManager.createQuery("select l from LogisticsOrderPackagesEntity l " +
                            "where l.logisticsOrder.id in (:ids) ", LogisticsOrderPackagesEntity.class)
                    .setParameter("ids", loIds)
                    .getResultList(), null);
    BigDecimal packsVolume = packs.stream()
            .map(LogisticsOrderPackagesEntity::getVolume)
            .map(volume -> volume.setScale(2, RoundingMode.UP))
            .reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
    BigDecimal packsGrossWeight = packs.stream()
            .map(LogisticsOrderPackagesEntity::getGrossWeight)
            .reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
    List<Long> transportationTypes = tls.stream()
            .map(tl -> tl.transportationType_id)
            .filter(Objects::nonNull).distinct()
            .collect(Collectors.toList());
    TransportationTypeEntity transportationType = transportationTypes.size() == 1 ? Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(TransportationTypeEntity.class, transportationTypes.get(0)), null) : null;

    String msg = leverageService.checkVolumeAndGrossWeightExceed(transportationType, packsVolume, packsGrossWeight);
    description = msg.equals("") ? description : msg;

    steps.add(new StormMasterStepMeta("step1", "Шаг 1", description));

    return steps;
  }
}
