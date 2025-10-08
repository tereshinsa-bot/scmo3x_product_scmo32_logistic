package ru.rightstep.logistic.models.scmo_rpt.service.models;

import ru.rightstep.scmo.domain.entity.mdm.ContractorContactEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorContactPhoneEntity;

import java.util.List;
import java.util.Objects;

public class MatchingStampLogisticApprovalModel {
	private String name;
	private String fullName;
	private String phone;

	public MatchingStampLogisticApprovalModel() {}

	public MatchingStampLogisticApprovalModel(
		String name,
		ContractorContactEntity c
		) {
		setName(name);
		setFullName(c.getFullName());
		List<ContractorContactPhoneEntity> phones = c.getActualPhones();
		if (phones != null)
			setPhone(phones.stream()
							.filter(s -> s.isDefaultValue())
							.map(p -> p.getExtention())
							.filter(Objects::nonNull)
							.findAny().orElse(null));
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}
}
