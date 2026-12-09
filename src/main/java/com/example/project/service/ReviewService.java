package com.example.project.service;

import com.example.project.config.fileupload.FileUpload;
import com.example.project.domain.Order;
import com.example.project.domain.OrderStatus;
import com.example.project.domain.Review;
import com.example.project.domain.Role;
import com.example.project.domain.Store;
import com.example.project.dto.review.AddReviewRequest;
import com.example.project.dto.review.ReviewResponse;
import com.example.project.dto.review.UpdateReviewRequest;
import com.example.project.repository.ReviewRepository;
import com.example.project.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderService orderService;
    private final StoreService storeService;
    private final FileUpload fileUpload;

    @Transactional
    public Review save(long id, MultipartFile file, AddReviewRequest request) {
        Order order = orderService.findById(id);

        //내 주문이고, 배달이 완료됐고, 아직 리뷰가 없어야 한다.
        if (!order.getUser().getEmail().equals(SecurityUtil.getCurrentUsername())) {
            throw new AccessDeniedException("not authorized");
        }
        if (order.getStatus() != OrderStatus.COMP) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "완료된 주문만 리뷰를 쓸 수 있습니다.");
        }
        if (reviewRepository.existsByOrder(order)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 리뷰를 작성한 주문입니다.");
        }

        if (file == null) {
            request.setPicture("");
        }
        else {
            if (!fileUpload.uploadReviewImg(request, file))
                throw new IllegalArgumentException("업로드할 파일이 없습니다.");
        }

        return reviewRepository.save(request.toEntity(order.getStore(), order.getUser(), order));
    }

    //update 코드
    @Transactional
    public Review update(long id, MultipartFile file, UpdateReviewRequest request) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("not found : " + id));

        authorizeReviewAuthor(review);

        if (file == null) {
            request.setPicture(review.getPicture());
        }
        else {
            if (!fileUpload.uploadReviewImg(request, file))
                throw new IllegalArgumentException("업로드할 파일이 없습니다.");
        }

        review.update(request.getContent(), request.getRating(), request.getPicture());

        return review;
    }

    @Transactional
    public void delete(long id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("not found : " + id));

        //삭제는 관리자도 가능
        if (!isAdmin()) {
            authorizeReviewAuthor(review);
        }
        reviewRepository.delete(review);
    }

    public List<Review> findByStore(long id) {

        Store store = storeService.findById(id);

        return reviewRepository.findByStore(store);
    }

    //리뷰를 추가한 유저인지 확인
    private static void authorizeReviewAuthor(Review review) {
        String email = SecurityUtil.getCurrentUsername();
        if (!review.getUser().getEmail().equals(email)) {
            throw new AccessDeniedException("not authorized");
        }
    }

    private static boolean isAdmin() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals(Role.ROLE_ADMIN.name()));
    }
}
