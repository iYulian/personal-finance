package ru.personal.finance.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.control.DeepClone;
import org.mapstruct.factory.Mappers;
import ru.personal.finance.common.Wallet;

@Mapper(mappingControl = DeepClone.class)
public abstract class UserMapper {

    public static final UserMapper INSTANCE = Mappers.getMapper(UserMapper.class);

    public abstract Wallet copyWallet(Wallet wallet);
}
