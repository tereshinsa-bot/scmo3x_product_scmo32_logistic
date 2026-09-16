package ru.rightstep.logistic;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.Test;

import ru.rightstep.logistic.models.scmo_lgstcs.service.impl.LogisticsOrderMessageOverride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class MessageOverrideInitTest {

	@Test
	void afterPropertiesSetFillsUserGroupDefinitions() throws Exception {
		var service = new LogisticsOrderMessageOverride();
		assertNull(definitions(service), "до инициализации список групп обязан быть пуст");

		service.afterPropertiesSet();

		var groups = definitions(service);
		assertNotNull(groups, "afterPropertiesSet обязан заполнить определения групп: "
				+ "getUserGroups() иначе падает с NPE");
		assertEquals(8, groups.size(), "определений групп заявки: " + groups);
	}

	private static List<?> definitions(LogisticsOrderMessageOverride service) throws Exception {
		Field field = LogisticsOrderMessageOverride.class.getDeclaredField("beanGroupsDefinitions");
		field.setAccessible(true);
		return (List<?>) field.get(service);
	}
}
