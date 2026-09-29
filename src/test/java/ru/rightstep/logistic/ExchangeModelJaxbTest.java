package ru.rightstep.logistic;

import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.List;

import javax.xml.namespace.QName;

import org.junit.jupiter.api.Test;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderModel;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderRoot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Модели обмена «Логистическая заявка» пришли из мейнлайна на javax.xml.bind и переведены на jakarta.
 * Потеря разметки компиляцию не рушит — она вылезла бы неверным XML при обмене.
 */
class ExchangeModelJaxbTest {

	@Test
	void orderIsMarshalledByItsAnnotations() throws Exception {
		var model = new LogisticsOrderModel();
		model.setCode("LO-1");
		model.setRequested_date(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
		model.setSupplier_id(42L);

		var xml = marshalNamed(model);

		assertTrue(xml.contains("code=\"LO-1\""), "номер заявки обязан стать XML-атрибутом:\n" + xml);
		assertTrue(xml.contains("2026-01-02"), "адаптер даты обязан отработать:\n" + xml);
		assertFalse(xml.contains("supplier_id"), "@XmlTransient-поле в XML попадать не должно:\n" + xml);
	}

	@Test
	void rootWrapsOrdersIntoNamedElements() throws Exception {
		var root = new LogisticsOrderRoot();
		root.setData(List.of(new LogisticsOrderModel()));

		var xml = marshal(root);

		assertTrue(xml.contains("<root"), "@XmlRootElement задаёт имя root:\n" + xml);
		assertTrue(xml.contains("<order"), "@XmlElement задаёт имя строки order:\n" + xml);
	}

	private String marshal(Object o) throws Exception {
		var writer = new StringWriter();
		JAXBContext.newInstance(o.getClass()).createMarshaller().marshal(o, writer);
		return writer.toString();
	}

	private <T> String marshalNamed(T o) throws Exception {
		var writer = new StringWriter();
		@SuppressWarnings("unchecked")
		var type = (Class<T>) o.getClass();
		JAXBContext.newInstance(type).createMarshaller()
				.marshal(new JAXBElement<>(new QName("probe"), type, o), writer);
		return writer.toString();
	}
}
