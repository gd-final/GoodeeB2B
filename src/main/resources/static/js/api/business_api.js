/** 사업자번호 확인 API */
async function apiCheckBizNo(bizNo) {
  const digits = bizNo.replace(/\D/g, '');
  try{
      const response = await axios.post('/api/auth/biz/no',
          {
              "b_no": digits
          },
          {
              headers: {
                  "X-CSRF-TOKEN": csrfToken
              }
          }
      );

    return response;
  }
  catch(error){
      console.error(error);
      console.error(error.response?.data);
      return error.response;
  }
}

/** 사업자 정보 진위 확인 API */
async function apiVerifyBizInfo(data) {
    try{
        const response = await axios.post('/api/auth/biz/detail', data,
            {
                headers: {
                    "X-CSRF-TOKEN": csrfToken
                }
            }
        );

        return response;
    }
    catch(error){
      console.error(error);
      return error.response;
    }
}

/** find-id Step 1: DB에 사업자번호가 존재하는지 확인 */
async function apiCheckBizNoInDb(bizNo) {
  const digits = bizNo.replace(/\D/g, '');
  try{
      const response = await axios.post('/api/auth/valid/biz/no',
          {
              "b_no": digits
          },
          {
              headers: {
                  "X-CSRF-TOKEN": csrfToken
              }
          }
      );

    return response;
  }
  catch(error){
      console.error(error);
      return error.response;
  }
}

/** find-id: 사업자 정보로 아이디 조회 */
async function apiFindId(data) {
    try{
        const response = await axios.post('/api/auth/find/id', data,
            {
                headers: {
                    "X-CSRF-TOKEN": csrfToken
                }
            }
        );

        return response;
    }
    catch(error){
      console.error(error);
      return error.response;
    }
}
