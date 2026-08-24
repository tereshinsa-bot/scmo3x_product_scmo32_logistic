package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_jm.JobStepLog;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.SetActualDateLeverageDocumentActionConfig;
import ru.rightstep.logistic.models.scmo_lgstcs.SetActualDateLeverageDocumentActionConfig.DATE_ACTUAL;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ReflectionUtil;

import static ru.rightstep.logistic.models.scmo_lgstcs.SetActualDateLeverageDocumentActionConfig.DATE_ACTUAL_VALUE.CURRENT;

/** Действие "Установка ФД" */
@Service(SetActualDateLeverageDocumentActionImpl.SERVICE_CODE)
public class SetActualDateLeverageDocumentActionImpl extends ServiceCommon implements IWorkflowAction<SetActualDateLeverageDocumentActionConfig, LeverageDocument> {

	public static final String SERVICE_CODE = "SetActualDateLeverageDocumentAction";





	@Override
	public Long getActionClassId() {
		return SyntheticId.build(SetActualDateLeverageDocumentActionImpl.class.getSimpleName());
	}

	@Override
	public Class<SetActualDateLeverageDocumentActionConfig> getActionClass() {
		return SetActualDateLeverageDocumentActionConfig.class;
	}

	@Override
	public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

		LeverageDocumentEntity enLeverageDocument = null;
		if (objectId != null) {
			enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, objectId);
		}
		if (enLeverageDocument == null) {
			String msg = String.format("Action \"%s\": leverage document not found!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		log.debug(String.format("Set actual date leverage document action perform start. Leverage document\"%s\".", enLeverageDocument.getStormSingleString()));

		if (action == null){
			String msg = String.format("Action \"%s\" settings not found!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		SetActualDateLeverageDocumentActionConfig actionConfig = (SetActualDateLeverageDocumentActionConfig) action;
		if (StringUtils.isBlank(actionConfig.map_date_actual)) {
			String msg = String.format("В настройках действия \"%s\" не указан атрибут для работы.", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		DATE_ACTUAL dateActual = DATE_ACTUAL.valueOf(actionConfig.map_date_actual);

		boolean useDateStDoc = false;
		LocalDateTime dateStDoc = null;
		if (DATE_ACTUAL.DATEACTUALEND.equals(dateActual) && actionConfig.use_date_from_stdoc &&
			enLeverageDocument.getChildDocuments() != null && !enLeverageDocument.getChildDocuments().isEmpty()) {
			LeverageDocumentEntity enStDoc = enLeverageDocument.getChildDocuments().stream()
				.filter(doc -> LeverageDocument.DOCUMENT_TYPE.ST.equals(doc.getDocumentType()))
				.findAny().orElse(null);
			if (enStDoc != null) {
				useDateStDoc = true;
				String fieldName = DATE_ACTUAL.DATEACTUALSTART.getField_name();
				PropertyDescriptor pd = BeanUtils.getPropertyDescriptor(enLeverageDocument.getClass(), fieldName);
				if (pd == null) {
					String msg = String.format("Ошибка при определении getter для атрибута \"%s\" ДИ приемки.", fieldName);
					throw new ApplicationException(msg);
				}
				Method getter = pd.getReadMethod();
				if (getter == null) {
					String msg = String.format("Для атрибута \"%s\" ДИ приемки не определен getter.", fieldName);
					throw new ApplicationException(msg);
				}
				try {
					dateStDoc = (LocalDateTime) getter.invoke(enStDoc);
				} catch (Exception ex) {
					throw new ApplicationException(ex.getLocalizedMessage(),ex);
				}
			}
		}

		String fieldName = dateActual.getField_name();
		PropertyDescriptor pd = BeanUtils.getPropertyDescriptor(enLeverageDocument.getClass(), fieldName);
		if (pd == null) {
			String msg = String.format("Ошибка при определении getter/setter для атрибута \"%s\", указанного в настройках действия \"%s\".", fieldName, SERVICE_CODE);
			throw new ApplicationException(msg);
		}
		Method getter = pd.getReadMethod();
		Method setter = pd.getWriteMethod();
		if (getter == null || setter == null) {
			String msg = String.format("Для атрибута \"%s\", указанного в настройках действия \"%s\", не определен getter или setter.", fieldName, SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		LocalDateTime date = null;
		if (useDateStDoc) {
			date = dateStDoc;
		} else if (CURRENT.name().equals(actionConfig.date_actual_value)) {
			date = LocalDate.now().atStartOfDay();
		}

		try {
			Object oldDate = getter.invoke(enLeverageDocument);
			if (oldDate == null && date != null || oldDate != null && date == null) {
				if (date != null) {
					if (DATE_ACTUAL.DATEACTUALSTART.equals(dateActual)) {
						if (enLeverageDocument.getDateActualEnd() != null && date.isAfter(enLeverageDocument.getDateActualEnd())) {
							throw new ApplicationException("Фактическая дата начала не может быть позже фактической даты завершения.");
						}
					} else if (DATE_ACTUAL.DATEACTUALEND.equals(dateActual)) {
						if (enLeverageDocument.getDateActualStart() == null) {
							throw new ApplicationException("Не введена фактическая дата начала.");
						}
						if (date.isBefore(enLeverageDocument.getDateActualStart())) {
							throw new ApplicationException("Фактическая дата завершения не может быть ранее фактической даты начала.");
						}
					}
				}
				setter.invoke(enLeverageDocument, date);
			}
		} catch (Exception ex) {
			throw new ApplicationException(ex.getLocalizedMessage(),ex);
		}

		String jobFieldName = dateActual.getJob_field_name();
		List<JobStepEntity> listJobStepEntity = enLeverageDocument.getLeverages().stream()
			.map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
			.collect(Collectors.toList());
		if (!listJobStepEntity.isEmpty()) {
			for (JobStepEntity enJobStep : listJobStepEntity) {
				JobStepLog mJobStepLog = StormEntity.findByID(JobStepLog.class, enJobStep.getId());
				ReflectionUtil.setFieldValue(mJobStepLog, jobFieldName, date, true);
				StormResult res = mJobStepLog.save(usr, true /*isSilent*/, true /*disableSec*/, null /*contextWp*/);
				if (!res.wasSuccessful()) {
					throw new ApplicationException(res.getLastMessage());
				}
			}
		}

		log.debug(String.format("Set actual date leverage document action perform end. Leverage document \"%s\".", enLeverageDocument.getStormSingleString()));
	}

	@Override
	public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

		LeverageDocumentEntity enLeverageDocument = null;
		if (objectId != null) {
			enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, objectId);
		}
		if (enLeverageDocument == null) {
			String msg = String.format("Action \"%s\": leverage document not found!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		log.debug(String.format("Set actual date leverage document action revert start. Leverage document \"%s\".", enLeverageDocument.getStormSingleString()));

		if (action == null){
			String msg = String.format("Action \"%s\" settings not found!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		SetActualDateLeverageDocumentActionConfig actionConfig = (SetActualDateLeverageDocumentActionConfig) action;

		if (actionConfig.reset_date_actual_on_revert) {
			if (StringUtils.isBlank(actionConfig.map_date_actual)) {
				String msg = String.format("В настройках действия \"%s\" не указан атрибут для работы.", SERVICE_CODE);
				throw new ApplicationException(msg);
			}

			LocalDateTime date = null;
			DATE_ACTUAL dateActual = DATE_ACTUAL.valueOf(actionConfig.map_date_actual);

			String jobFieldName = dateActual.getJob_field_name();
			List<JobStepEntity> listJobStepEntity = enLeverageDocument.getLeverages().stream()
				.map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
				.collect(Collectors.toList());
			if (!listJobStepEntity.isEmpty()) {
				for (JobStepEntity enJobStep : listJobStepEntity) {
					JobStepLog mJobStepLog = StormEntity.findByID(JobStepLog.class, enJobStep.getId());
					ReflectionUtil.setFieldValue(mJobStepLog, jobFieldName, date, true);
					StormResult res = mJobStepLog.save(usr, true /*isSilent*/, true /*disableSec*/, null /*contextWp*/);
					if (!res.wasSuccessful()) {
						throw new ApplicationException(res.getLastMessage());
					}
				}
			}

			String fieldName = dateActual.getField_name();
			PropertyDescriptor pd = BeanUtils.getPropertyDescriptor(enLeverageDocument.getClass(), fieldName);
			Method setter = pd.getWriteMethod();
			if (setter == null) {
				String msg = String.format("Для атрибута \"%s\", указанного в настройках действия \"%s\", не определен setter.", fieldName, SERVICE_CODE);
				throw new ApplicationException(msg);
			}
			try {
				setter.invoke(enLeverageDocument, date);
			} catch (Exception ex) {
				throw new ApplicationException(ex.getLocalizedMessage(), ex);
			}
		}

		log.debug(String.format("Set actual date leverage document action revert end. Leverage document \"%s\".", enLeverageDocument.getStormSingleString()));
	}

	@Override
	public boolean isSuitableFor(Class<?> c) {
		Object o = null;
		try {
			o = c.newInstance();
		} catch (Exception ex) {
			log.debug(ex.getLocalizedMessage(),ex);
		}
		return (o != null && o instanceof LeverageDocument);
	}

}
