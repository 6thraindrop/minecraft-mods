package coppercircuits.wire;

/** 레드스톤 가루가 신호를 내지 않게 잠시 끄는 스위치. */
public interface DustSwitch {
	/** @return 바꾸기 전의 값 */
	boolean coppercircuits$setSignalling(boolean signalling);
}
