package com.example.placetrack.mapper;

import com.example.placetrack.dto.ApiDtos.UserView;
import com.example.placetrack.model.entity.UserAccount;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "companyName", source = "company.name")
    UserView toView(UserAccount user);
}
