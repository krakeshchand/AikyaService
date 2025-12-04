package com.rishian.aikya.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.rishian.aikya.dto.LoginResponseDTO;
import com.rishian.aikya.dto.LoginUserDTO;
import com.rishian.aikya.dto.UsersDTO;

public interface ILoginService {
	public LoginResponseDTO userLogin(LoginUserDTO loginUserDto) throws JsonMappingException, JsonProcessingException;
	
	UsersDTO fetchUserContext(String username);
    
    LoginResponseDTO finishLogin(UsersDTO userDTO) throws JsonMappingException, JsonProcessingException;
    
    public void enableUserMfa(String username, String secret);

}
