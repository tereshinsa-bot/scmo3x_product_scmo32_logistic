package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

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

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.JobLeverageCompletedMessageActionCfg;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageType;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessageRecipient;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageOverride;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageService;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.scmo.storm.base.StormEntity.STR_EMPTY;

@Service(JobLeverageCompletedMessageActionImpl.COMPONENT_NAME)
public class JobLeverageCompletedMessageActionImpl extends ServiceCommon implements IWorkflowAction<JobLeverageCompletedMessageActionCfg, StormEntity>, IUpdateLang {

  protected static final String COMPONENT_NAME = "JobLeverageCompletedMessageActionImpl";

  @Autowired
  private IObjectMessageService objectMessageService;

  @Override
  public void updateLang() {
    LangRU.put(COMPONENT_NAME + ".name", "Уведомление о выполнении плеча заявки", "Notification of the completion of the order leverage");
    LangRU.put(COMPONENT_NAME + ".description", "Отправка уведомления по заявке о выполнении плеча", "Sent notification by order about the completion of the leverage");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(JobLeverageCompletedMessageActionImpl.class.getSimpleName());
  }

  @Override
  public Class<JobLeverageCompletedMessageActionCfg> getActionClass() {
    return JobLeverageCompletedMessageActionCfg.class;
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

    JobLeverageCompletedMessageActionCfg cfg = (JobLeverageCompletedMessageActionCfg) action;

    List<TransportationLogViewEntity> leverages = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "join e.jobComponentLogistic.documentLines lines " +
        "where lines.document.id = :docId " +
        "  and e.bomLevel > 1 and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
      .setParameter("docId", objectId)
      .setParameter("type", LEVERAGE)
      .getResultList();
    if (leverages.isEmpty()) {
      return;
    }

    Class<? extends StormEntity> c = LogisticsOrder.class;

    MetaEntity me = MetaEntity.getForEntityClass(c);

    String subject = "Выполнение плеча заявки № %s по маршруту %s."; //параметры: Номер заявки, Название маршрута
    String str1 = "Выполнено плечо: %s %s - %s."; //параметры: Тип услуги, Грузоотправитель, Грузополучатель
    String str2 = "Следующее плечо: %s %s - %s."; //параметры: Тип услуги, Грузоотправитель, Грузополучатель

    for (TransportationLogViewEntity leverage : leverages) {
      ItemLogisticEntity il = leverage.getItemLogistic();
      LogisticsOrderEntity lo = leverage.getLogisticsorder();
      if (il == null || lo == null) {
        continue;
      }
      TransportationLogViewEntity nextLeverage = null;
      if (leverage.getParentJobComponent() != null && leverage.getParentJobComponent().getBomLevel() > 1) {
        nextLeverage = entityManager.find(TransportationLogViewEntity.class, leverage.getParentJobComponent().getId());
      }
      String body = String.format(str1,
        il.getServiceType() != null ? il.getServiceType().getName() : STR_EMPTY,
        il.getShipper() != null ? il.getShipper().getStormSingleString() : STR_EMPTY,
        il.getReceiver() != null ? il.getReceiver().getStormSingleString() : STR_EMPTY
      );
      if (nextLeverage != null) {
        ItemLogisticEntity iln = nextLeverage.getItemLogistic();
        body += System.lineSeparator();
        body += String.format(str2,
          iln.getServiceType() != null ? iln.getServiceType().getName() : STR_EMPTY,
          iln.getShipper() != null ? iln.getShipper().getStormSingleString() : STR_EMPTY,
          iln.getReceiver() != null ? iln.getReceiver().getStormSingleString() : STR_EMPTY
        );
      }

      ObjectMessage msg = new ObjectMessage();
      msg.objectId = lo.getId();
      msg.me_id = me.id;
      msg.messageType = ObjectMessageType.NOTIFICATION.name();
      msg.subject = String.format(subject, lo.getCode(), lo.getRouterevision() != null ? lo.getRouterevision().getName() : STR_EMPTY);
      msg.body = body;
      StormResult res = msg.save(usr, false, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }

      Set<Long> userIds = new HashSet<>();

      if (StringUtils.isNotBlank(cfg.sendTo_ids)) {
        userIds.addAll(ScmoTools.StringToIds(cfg.sendTo_ids));
      }

      if (StringUtils.isNotBlank(cfg.sendToBeans)) {
        IObjectMessageOverride msgBean = objectMessageService.getObjectMessageOverride(c);
        if (msgBean != null) {
          List<UserGroupComplex> grps = msgBean.getUserGroups();
          if (grps != null && !grps.isEmpty()) {
            Map<String, UserGroupComplex> grpMap = grps.stream()
              .collect(Collectors.toMap(g -> g.code, Function.identity(), (f, s) -> f));
            StormEntity se = StormEntity.findByID(c, lo.getId());
            if (se != null) {
              for (String grpBean : cfg.sendToBeans.split(StormEntity.STR_COMMA)) {
                UserGroupComplex grp = grpMap.get(grpBean.trim());
                if (grp != null) {
                  userIds.addAll(grp.getUserIds(se));
                }
              }
            }
          }
        }
      }

      for (Long userId : userIds) {
        ObjectMessageRecipient rcpt = new ObjectMessageRecipient();
        rcpt.message_id = msg.getId();
        rcpt.user_id = userId;
        res = rcpt.save(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }

  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LeverageDocument.class.isAssignableFrom(c);
  }

}
