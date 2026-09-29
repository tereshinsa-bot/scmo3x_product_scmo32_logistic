package ru.rightstep.logistic.models.scmo_lgstcs;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Lists;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IStormCRUDAction.CountHolder;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.components.services.impl.ErrorInfo;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.storm.meta.StormStepBoxMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

@StormLang(ru = "Смена шага", en = "Change Step")
public class LeverageDocumentChangeStepModal extends StormEntityModal<Long> {

  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Сменить шаг", "Change Step");
  }

  @StormColumn(orderNum = 10)
  @StormValidator(required = true, screenRequired = true)
  @StormEntityRef(lazyLinkTo = WorkflowStep.class, backFilterJS = "bf().in('id', O.workflowStep_ids || 0).endBf")
  @StormLang(en = "Step", ru = "Шаг")
  public Long workflowStep_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String workflowStep_ids;


  @Override
  protected Long convertParentData(StormEntity parentRec) {
    return parentRec.id;
  }


  @Override
  public StormEntity initModalRecord(List<? extends StormEntity> parentRecords, UserBase usr, Locale locale) {
    LeverageDocumentChangeStepModal rec = (LeverageDocumentChangeStepModal) super.initModalRecord(parentRecords, usr, locale);

    if (parentRecords != null && !parentRecords.isEmpty()) {
      List<Long> wfStepIds = parentRecords.stream()
        .map(m -> ((LeverageDocument) m).workflowStep_id)
        .distinct().collect(Collectors.toList());
      if (wfStepIds.size() > 1) {
        throw new ApplicationException("Множественное редактирование шага рабочего процесса возможно только для одинакового шага выбранных Документов Исполнения.");
      }
      if (!wfStepIds.isEmpty()) {
        LeverageDocument doc = (LeverageDocument) parentRecords.get(0);
        StormStepBoxMeta stepBoxMeta = doc.buildStepBoxMeta("stepbox", null, usr);
        List<Long> workflowStepIds = new ArrayList<>();
        for (StormStepBoxMeta.Step step : stepBoxMeta.getSteps()) {
          if (Objects.equals(step.getId(), stepBoxMeta.getCurrentStepId()) || !step.isEnabled()) {
            continue;
          }
          if (step.getChild() != null) {
            step.getChild().stream()
              .filter(StormStepBoxMeta.Step::isEnabled)
              .map(StormStepBoxMeta.Step::getId).filter(Objects::nonNull)
              .forEach(workflowStepIds::add);
          }
          if (step.getId() != null) {
            workflowStepIds.add(step.getId());
          }
        }
        rec.workflowStep_ids = ScmoTools.IdsToString(workflowStepIds);
      }
    }
    return rec;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(
      new StormAction<LeverageDocumentChangeStepModal>("execute", "Выполнить") {

        @Override
        protected ResponseEntity<?> execute(LeverageDocumentChangeStepModal model, UserBase usr) {
          try {
            Locale locale = HttpRequestHelper.getCurrentLocale();
            IWorkflowService wfService = Storm.getBean(IWorkflowService.class);
            List<Long> selectedDocIds = obtainParentData(model._parentData, Long.class, usr);
            CountHolder ch = new CountHolder();
            for (Long docId : selectedDocIds) {
              try {
                wfService.changeStep(LeverageDocumentEntity.class, docId, model.workflowStep_id, usr, null, false, locale);
                ch.addSucceeded(1L);
              } catch (Exception ex) {
                log.error(ex.getLocalizedMessage(), ex);
                ch.addFailed(1L);
                String msg = ex instanceof ApplicationException ? ex.getMessage() : ex.getLocalizedMessage();
                ch.addErrorInfo(docId, null, msg);
              }
            }

            if (ch.getFailed() > 0 && selectedDocIds.size() == 1) {
              ErrorInfo err = ch.getErrorList().get(0);
              return BaseController.internalServerError(usr, false, err.getMessage());
            }

            if (selectedDocIds.size() > 1 || ch.getFailed() > 0) {
              String parentEntityFullName = StormEntity.entityFullName(LeverageDocument.class);
              StormResult stormResult = StormResult.bulkProcess(usr, false, parentEntityFullName, ch.getSucceeded(), ch.getFailed(), ch.getErrorList());
              ObjectNode jsonResult = JsonHelper.newObject();
              jsonResult.set("recordsBatch", JsonHelper.objectToJsonNode(ch));
              jsonResult.set("result", JsonHelper.objectToJsonNode(stormResult));
              return BaseController.ok(jsonResult);
            }

            return BaseController.ok();
          } catch (Exception ex) {
            log.error(ex.getLocalizedMessage(), ex);
            ApplicationException aex = ApplicationException.createFromException(ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }

      }
    );
  }

}
