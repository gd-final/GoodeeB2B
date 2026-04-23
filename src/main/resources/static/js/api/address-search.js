function openAddressSearch(zipcodeId, addressId, detailId) {

    new daum.Postcode({

        oncomplete: function(data) {

            let addr = '';

            if (data.userSelectedType === 'R') {
                addr = data.roadAddress;
            } else {
                addr = data.jibunAddress;
            }

            // 우편번호
            document.getElementById(zipcodeId).value = data.zonecode;

            // 주소
            document.getElementById(addressId).value = addr;

            // 추가 : 상세주소 포커스
            if(detailId){
                document.getElementById(detailId).focus();
            }

        }

    }).open();

}