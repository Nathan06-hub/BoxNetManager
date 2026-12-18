package model;

public class AppareilBloqueException extends BoxNetException {
    private static final long serialVersionUID= 1L;
    private final String adresseMac;
    private final String nomAppareil;

    public AppareilBloqueException(String adresseMac, String nomAppareil, String message){
        super(message);
        this.adresseMac= adresseMac;
        this.nomAppareil=nomAppareil;
    }
    public AppareilBloqueException(String adresseMac, String nomAppareil, String message ,Throwable cause){
        super(message, cause);
        this.adresseMac= adresseMac;
        this.nomAppareil=nomAppareil;
    }
    public String getAdresseMac(){
        return adresseMac;
    }
    public String getNomAppareil(){
        return nomAppareil;
    }
}
