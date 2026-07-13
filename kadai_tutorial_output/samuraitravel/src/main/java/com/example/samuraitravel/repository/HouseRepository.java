package com.example.samuraitravel.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.samuraitravel.entity.House;

public interface HouseRepository extends JpaRepository<House, Integer>{
	
	//管理者用一覧ページ　AdminHouseController
	public Page<House> findByNameLike(String keyword, Pageable pageable);
	
	
	//全ユーザー用一覧ページ　HouseController
	//民宿名または住所・キーワードで検索　新着順と料金が安い順
	public Page<House> findByNameLikeOrAddressLikeOrderByCreatedAtDesc(String nameKeyword, String addressKeyword, Pageable pageable);  
	public Page<House> findByNameLikeOrAddressLikeOrderByPriceAsc(String nameKeyword, String addressKeyword, Pageable pageable);  
	//住所・キーワードで検索　新着順と料金が安い順
	public Page<House> findByAddressLikeOrderByCreatedAtDesc(String area, Pageable pageable);
	public Page<House> findByAddressLikeOrderByPriceAsc(String area, Pageable pageable);
	//指定した金額以下の民宿を検索　新着順と料金が安い順
	public Page<House> findByPriceLessThanEqualOrderByCreatedAtDesc(Integer price, Pageable pageable);
	public Page<House> findByPriceLessThanEqualOrderByPriceAsc(Integer price, Pageable pageable); 
	//全てを検索　新着順と料金が安い順
	public Page<House> findAllByOrderByCreatedAtDesc(Pageable pageable);
	public Page<House> findAllByOrderByPriceAsc(Pageable pageable);
	
	//トップページ用
	public List<House> findTop10ByOrderByCreatedAtDesc();
}
