package model;

public class AdresseMacInvalideException extends BoxNetException {
    private static final long serialVersionUID = 1L;
    private final String adresseMac;


    public AdresseMacInvalideException(String adresseMac,String message){
        super(message);
        this.adresseMac = adresseMac;
    }
    public AdresseMacInvalideException (String adresseMac, String message,Throwable cause){
        super(message,cause);
        this.adresseMac = adresseMac;
    }
    public String getAdresseMac(){
        return adresseMac;
    }
}
